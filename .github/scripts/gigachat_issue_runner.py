#!/usr/bin/env python3
"""Read-only GigaChat issue runner with strict trigger and secret guards."""
import json, os, re, ssl, subprocess, sys, uuid
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

API = "https://api.github.com"
GIGA = "https://api.giga.chat"
DEFAULT_REF = "feature/nagaplas-foundation-001"
COMMAND = "/gigachat analyze"
MAX_FILES, MAX_FILE_CHARS, MAX_CONTEXT_CHARS = 100, 16000, 80000
MAX_RAW_FILE_BYTES = 1_000_000
MAX_PROMPT_TOKENS, MAX_OUTPUT_TOKENS = 28000, 3000
MAX_CONTRACT_OUTPUT_TOKENS = 7000

SYSTEM = (
    "Ты независимый read-only инженерный аналитик NAGAPLAS. Анализируй фактическое состояние переданных исходников относительно задания Issue, "
    "а не пересказывай Issue и не повторяй общие рекомендации. Сначала сформулируй конкретный инженерный вопрос, затем сопоставь требования Issue "
    "с реальным кодом и документами. Каждое существенное замечание подтверждай точным путём и диапазоном строк из переданных файлов. "
    "Если доказательства нет, помечай вывод UNKNOWN или UNDERSPECIFIED. Разделяй VERIFIED, REPORTED, INFERRED, HYPOTHESIS, UNDERSPECIFIED и UNKNOWN. "
    "Не выдумывай файлы, символы, строки, требования, тесты или результаты CI. Не заявляй о внесении изменений и не подменяй анализ общими советами. "
    "Если контекст не относится к заданию или недостаточен, прямо скажи это и перечисли недостающие файлы. Отвечай по-русски."
)

CONTRACT_SYSTEM = (
    "Ты независимый аудитор инженерных контрактов NAGAPLAS. Режим CONTRACT_REVIEW: анализируй нормативный текст, определения, "
    "предпосылки, математические утверждения, алгоритмические предложения, численные гарантии, доказательства и тестовые оракулы. "
    "Не требуй исходный код как условие аудита самого контракта и не отвечай, что аудит невозможен без реализации. "
    "Разделяй VERIFIED (факт наличия в переданном тексте), PROVEN (математически доказано только при явно перечисленных предпосылках), "
    "REPORTED, INFERRED, HYPOTHESIS, UNDERSPECIFIED, UNKNOWN и CONTRADICTED. "
    "Для каждого существенного finding укажи уникальный ID, severity BLOCKER/MAJOR/MINOR/OBSERVATION и точную ссылку строго в формате PART-NNN.md:СТРОКА-СТРОКА. " 
    "Если в PART-001 передан явный реестр требований R-xx, перенеси в CLAUSE REGISTER каждый ID этого реестра без пропусков. "
    "проблему, контрпример или сценарий, последствие, недостающую предпосылку и минимальную кандидатную правку контракта. "
    "Не принимай решения за владельца: tolerance, rounding bounds, degenerate policy, product semantics и нормативный приоритет "
    "остаются OWNER DECISION, если источник их не определяет. Не выдумывай строки, формулы, тестовые результаты или источники. "
    "Тестовые предложения не называй выполненными. Не смешивай математическое доказательство с доказательством корректности реализации. "
    "Сверяй межчастевые зависимости только если обе стороны реально переданы. Для частичной партии сохраняй findings и вопросы, "
    "но не объявляй весь ADR-006 завершённым. Отвечай по-русски, предметно и без общих советов."
)

SECRET_PATTERNS = (
    ("private_key", re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----")),
    ("github_token", re.compile(r"\bgh[pousr]_[A-Za-z0-9]{20,}\b")),
    ("gitlab_token", re.compile(r"\bglpat-[A-Za-z0-9_-]{20,}\b")),
    ("slack_token", re.compile(r"\bxox[baprs]-[A-Za-z0-9-]{15,}\b")),
    ("aws_access_key", re.compile(r"\b(?:AKIA|ASIA)[A-Z0-9]{16}\b")),
    ("google_api_key", re.compile(r"\bAIza[0-9A-Za-z_-]{30,}\b")),
    ("authorization_header", re.compile(r"(?im)^\s*authorization\s*:\s*(?:bearer|basic)\s+[A-Za-z0-9._~+/=-]{12,}")),
    ("api_key_header", re.compile(r"(?im)^\s*x-api-key\s*:\s*[A-Za-z0-9._~+/=-]{12,}")),
    ("url_credentials", re.compile(r"\b[a-z][a-z0-9+.-]*://[^/\s:@]+:[^/\s@]{8,}@")),
    ("jwt", re.compile(r"\beyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\b")),
    ("credential_assignment", re.compile(
        r"""(?im)\b(?:api[_-]?key|access[_-]?token|refresh[_-]?token|client[_-]?secret|secret[_-]?key|aws[_-]?secret[_-]?access[_-]?key|password|passwd|authorization|auth[_-]?key|secret|token)\b\s*[:=]\s*["']?([A-Za-z0-9_./+=-]{12,})"""
    )),
)
PLACEHOLDER_VALUES = {
    "changeme", "change_me", "example", "example_key", "dummy", "redacted",
    "placeholder", "your_api_key", "your_token", "your_secret", "replace_me",
    "replace-with-your-key", "xxxxxxxxxxxx", "not-a-real-key-1234567890",
}


def request_json(url, method="GET", payload=None, headers=None, context=None, timeout=60):
    data = None if payload is None else json.dumps(payload, ensure_ascii=False).encode("utf-8")
    h = {"Accept": "application/json", "User-Agent": "NAGAPLAS-GigaChat-Bridge/1.1"}
    if data is not None:
        h["Content-Type"] = "application/json"
    h.update(headers or {})
    req = Request(url, data=data, headers=h, method=method)
    with urlopen(req, timeout=timeout, context=context) as response:
        return json.loads(response.read().decode("utf-8"))


def gh(repo, path, token, method="GET", payload=None):
    return request_json(
        f"{API}/repos/{repo}/{path}", method, payload,
        {"Authorization": f"Bearer {token}", "X-GitHub-Api-Version": "2022-11-28"}
    )


def comment(repo, number, token, body):
    return gh(repo, f"issues/{number}/comments", token, "POST", {"body": body})


def event_data():
    with open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8") as f:
        return json.load(f)


def command_body(event, event_name):
    if event_name == "issues":
        return (event.get("issue") or {}).get("body") or ""
    if event_name == "issue_comment":
        return (event.get("comment") or {}).get("body") or ""
    return ""


def has_explicit_command(body):
    """Only a standalone command line outside Markdown fences and HTML comments is executable."""
    fence = None
    in_html_comment = False
    for line in (body or "").splitlines():
        current_line = line
        if in_html_comment:
            if "-->" not in current_line:
                continue
            current_line = current_line.split("-->", 1)[1]
            in_html_comment = False
        if "<!--" in current_line:
            before, after = current_line.split("<!--", 1)
            if "-->" not in after:
                in_html_comment = True
                current_line = before
            else:
                current_line = before + after.split("-->", 1)[1]
        stripped = current_line.strip()
        marker = re.match(r"^(\x60{3,}|~{3,})", stripped)
        if marker:
            mark = marker.group(1)
            if fence is None:
                fence = (mark[0], len(mark))
            elif mark[0] == fence[0] and len(mark) >= fence[1]:
                fence = None
            continue
        if fence is None and stripped == COMMAND:
            return True
    return False


def is_authorized_trigger(event, event_name, repository):
    if event_name not in ("issues", "issue_comment"):
        return False
    issue = event.get("issue") or {}
    if issue.get("pull_request"):
        return False
    owner = (repository or "").split("/", 1)[0].casefold()
    sender = ((event.get("sender") or {}).get("login") or "").casefold()
    return bool(owner and sender == owner and has_explicit_command(command_body(event, event_name)))


def write_trigger_output(triggered):
    output = os.environ.get("GITHUB_OUTPUT")
    if output:
        with open(output, "a", encoding="utf-8") as f:
            f.write("triggered=" + ("true" if triggered else "false") + "\n")
    print("TRIGGER=ACCEPTED" if triggered else "TRIGGER=IGNORED")


def target_ref(body):
    m = re.search(r"(?im)^\s*(?:branch|ветка)\s*:\s*([A-Za-z0-9._/-]+)\s*$", body or "")
    ref = m.group(1) if m else DEFAULT_REF
    if (
        ref in ("main", "master") or ref.startswith(("release/", "-"))
        or ".." in ref or "//" in ref or ref.endswith(("/", "."))
        or "@{" in ref or not re.fullmatch(r"[A-Za-z0-9._/-]+", ref)
    ):
        raise ValueError("Для анализа укажи корректную рабочую ветку, не main/master/release.")
    return ref


def contract_output_issues(answer_text, files):
    """Validate contract-review citations and coverage of an explicit source clause register."""
    source_by_name = {
        os.path.basename(path): text
        for path, text in files
        if re.fullmatch(r"PART-\d{3}\.md", os.path.basename(path))
    }
    citation_pattern = re.compile(r"\b(PART-\d{3})(?:\.md)?\s*:\s*(\d+)\s*[-–]\s*(\d+)\b")
    citations = list(citation_pattern.finditer(answer_text or ""))
    issues = []
    cited_parts = {m.group(1) + ".md" for m in citations}
    for part in sorted(cited_parts - set(source_by_name)):
        issues.append("Ссылка ведёт на непереданный файл " + part)

    for citation in citations:
        part = citation.group(1) + ".md"
        if part not in source_by_name:
            continue
        numbered_lines = []
        for line in source_by_name[part].splitlines():
            prefix = re.match(r"^(\d{4})\s*\|", line)
            if prefix:
                numbered_lines.append(int(prefix.group(1)))
        if not numbered_lines:
            continue
        first, last = int(citation.group(2)), int(citation.group(3))
        min_line, max_line = min(numbered_lines), max(numbered_lines)
        if first < min_line or last < first or last > max_line:
            issues.append(
                f"Ссылка {part}:{first}-{last} выходит за допустимые строки {min_line}-{max_line}"
            )

    findings = list(re.finditer(
        r"(?im)^\s*(?:\d+\.\s*)?(?:\*\*)?ID:\s*([A-Za-z0-9_-]+)"
        r"|^\s*#{1,6}\s*(?:BLOCKER|MAJOR|MINOR|OBSERVATION)\s+([A-Z][A-Z0-9_-]+)",
        answer_text or ""
    ))
    for index, match in enumerate(findings):
        block_end = findings[index + 1].start() if index + 1 < len(findings) else len(answer_text)
        block = answer_text[match.start():block_end]
        finding_id = match.group(1) or match.group(2)
        if not citation_pattern.search(block):
            issues.append("Finding " + finding_id + " не содержит точной ссылки PART-NNN.md:строка-строка")

    def payload_line(line):
        return re.sub(r"^\d{4}\s*\|\s?", "", line)

    expected_ids = set()
    in_source_register = False
    for line in source_by_name.get("PART-001.md", "").splitlines():
        content = payload_line(line)
        if re.match(r"^##\s*3\.\s*Реестр требований", content):
            in_source_register = True
            continue
        if in_source_register and re.match(r"^##\s", content):
            break
        if in_source_register:
            match_id = re.search(r"\|\s*(R-\d{2})\s*\|", content)
            if match_id:
                expected_ids.add(match_id.group(1))

    report_register_lines = []
    in_report_register = False
    for line in (answer_text or "").splitlines():
        if re.match(r"^\s*#{1,6}\s*.*CLAUSE\s+REGISTER", line, re.I):
            in_report_register = True
            continue
        if in_report_register and re.match(r"^\s*#{1,6}\s", line):
            break
        if in_report_register:
            report_register_lines.append(line)
    if expected_ids and not in_report_register:
        issues.append("Отсутствует отдельный раздел CLAUSE REGISTER для полного реестра требований PART-001")
    elif expected_ids:
        covered = set(re.findall(r"\bR-\d{2}\b", "\n".join(report_register_lines)))
        missing_ids = sorted(expected_ids - covered)
        if missing_ids:
            issues.append("В CLAUSE REGISTER пропущены исходные ID: " + ", ".join(missing_ids))
    return issues

def requested_mode(body):
    """Select one allow-listed runner mode from an explicit issue field."""
    values = [
        line.split(":", 1)[1].strip().lower()
        for line in (body or "").splitlines()
        if line.strip().lower().startswith("gigachat_mode:")
    ]
    if not values:
        return "implementation_review"
    if len(values) != 1:
        raise ValueError("Укажи ровно одно поле GIGACHAT_MODE.")
    if values[0] not in ("implementation_review", "contract_review"):
        raise ValueError("GIGACHAT_MODE должен быть implementation_review или contract_review.")
    return values[0]


def requested_paths(body):
    m = re.search(r"(?ims)^#{1,4}\s*(?:файлы для анализа|files to analyze)\s*\n(.*?)(?=^#{1,4}\s|\Z)", body or "")
    if not m:
        return []
    result = []
    for line in m.group(1).splitlines():
        path = re.sub(r"^\s*[-*]\s*", "", line.strip()).strip(chr(96) + " ")
        if path and not path.startswith("http"):
            result.append(path)
    return list(dict.fromkeys(result))


def allowed(path):
    if not path or path.startswith(("/", "\\")) or "\\" in path:
        return False
    parts = path.split("/")
    if any(x in ("", ".", "..") for x in parts):
        return False
    p = path.lower()
    if any(x in {".git", "build", ".gradle", "node_modules", "vendor", "dist"} for x in parts):
        return False
    if any(x in p for x in (
        "secret", "credential", "keystore", "local.properties", ".env",
        "private_key", "password", "token", ".netrc", ".npmrc", "id_rsa"
    )) or p.endswith("gradle.properties"):
        return False
    if p.endswith((".pem", ".key", ".p12", ".jks", ".keystore", ".png", ".jpg", ".jpeg",
                   ".pdf", ".apk", ".aab", ".zip", ".jar", ".class", ".so", ".bin")):
        return False
    return p.endswith((".md", ".txt", ".csv", ".json", ".kt", ".kts", ".java", ".cpp",
                       ".hpp", ".h", ".c", ".cmake", ".xml", ".yml", ".yaml", ".gradle"))


def secret_findings(text):
    findings = []
    for category, pattern in SECRET_PATTERNS:
        for match in pattern.finditer(text):
            if category == "credential_assignment":
                value = (match.group(1) or "").strip().strip("\"'").lower()
                if value in PLACEHOLDER_VALUES or value.startswith(("your_", "replace_", "example_", "secrets.", "vars.", "env.", "os.environ", "os.getenv", "buildconfig.", "system.getenv", "json.load", "response.", "token.")):
                    continue
            findings.append(category)
            break
    return sorted(set(findings))


def priority(path):
    p = path.lower()
    if any(x in p for x in ("master_prompt", "roadmap", "contract", "registry")):
        return 0
    if p.startswith(("docs/", "native-core/")):
        return 1
    if "/test" in p or p.startswith("tests/"):
        return 2
    if p.startswith("app/src/"):
        return 3
    if p.startswith(".github/"):
        return 4
    return 5


def read_files(ref, wanted):
    subprocess.run(["git", "check-ref-format", "--branch", ref], check=True,
                   capture_output=True, text=True, timeout=10)
    subprocess.run(["git", "fetch", "--no-tags", "--depth=1", "origin", ref], check=True,
                   capture_output=True, text=True, timeout=90)
    sha = subprocess.run(["git", "rev-parse", "FETCH_HEAD"], check=True,
                         capture_output=True, text=True, timeout=10).stdout.strip()
    names = subprocess.run(["git", "ls-tree", "-r", "--name-only", sha], check=True,
                           capture_output=True, text=True, timeout=30).stdout.splitlines()
    known = set(names)
    missing = [p for p in wanted if p not in known]
    excluded = [p for p in wanted if p in known and not allowed(p)]
    chosen = [p for p in wanted if p in known and allowed(p)] if wanted else sorted(
        (p for p in names if allowed(p)), key=lambda p: (priority(p), p)
    )[:MAX_FILES]
    result, total = [], 0
    for path in chosen:
        if len(result) >= MAX_FILES or total >= MAX_CONTEXT_CHARS:
            excluded.append(path + " [лимит контекста]")
            continue
        data = subprocess.run(["git", "show", f"{sha}:{path}"], capture_output=True,
                              timeout=20, check=False).stdout
        if not data or b"\x00" in data:
            excluded.append(path + " [пустой или бинарный файл]")
            continue
        if len(data) > MAX_RAW_FILE_BYTES:
            excluded.append(path + " [превышен лимит безопасного сканирования]")
            continue
        try:
            text = data.decode("utf-8")
        except UnicodeDecodeError:
            excluded.append(path + " [не UTF-8]")
            continue
        findings = secret_findings(text)
        if findings:
            raise ValueError("Потенциальные секреты обнаружены в файле " + path
                             + " (категории: " + ", ".join(findings) + "). Передача контекста отменена.")
        numbered = "\n".join(f"{i:04d} | {line}" for i, line in enumerate(text.splitlines(), 1))
        if len(numbered) > MAX_FILE_CHARS:
            numbered = numbered[:MAX_FILE_CHARS] + "\n[FILE TRUNCATED: per-file limit]"
        room = MAX_CONTEXT_CHARS - total
        if len(numbered) > room:
            numbered = numbered[:room] + "\n[FILE TRUNCATED: total context limit]"
        result.append((path, numbered))
        total += len(numbered)
    return sha, result, missing, excluded


def count_tokens(token, model, text, tls):
    result = request_json(f"{GIGA}/v1/tokens/count", "POST", {"model": model, "input": [text]},
                          {"Authorization": f"Bearer {token}"}, tls)

    def walk(value):
        if isinstance(value, dict):
            for key, item in value.items():
                if key in ("tokens", "token_count", "count"):
                    if isinstance(item, int):
                        return item
                    if isinstance(item, list) and item and all(isinstance(x, (int, float)) for x in item):
                        return len(item)
                found = walk(item)
                if found is not None:
                    return found
        elif isinstance(value, list):
            for item in value:
                found = walk(item)
                if found is not None:
                    return found
        return None

    return walk(result)


def main():
    event = event_data()
    event_name = os.environ.get("GITHUB_EVENT_NAME", "")
    repo = os.environ["GITHUB_REPOSITORY"]
    if not is_authorized_trigger(event, event_name, repo):
        print("TRIGGER=IGNORED")
        return
    token = os.environ["GITHUB_TOKEN"]
    issue = event.get("issue") or {}
    number = issue.get("number")
    if not number:
        raise ValueError("Не найден номер Issue.")
    issue_data = gh(repo, f"issues/{number}", token)
    issue_body = issue_data.get("body") or ""
    ref = target_ref(issue_body)
    files_wanted = requested_paths(issue_body)
    mode = requested_mode(issue_body)
    system_prompt = CONTRACT_SYSTEM if mode == "contract_review" else SYSTEM
    trigger = str((event.get("comment") or {}).get("id")
                  or str(issue.get("id") or number) + "-" + str(issue.get("updated_at", "")))
    marker = f"<!-- nagaplas-gigachat-run:{trigger} -->"
    old_comments = gh(repo, f"issues/{number}/comments?per_page=100", token)
    if isinstance(old_comments, list) and any(marker in (x.get("body") or "") for x in old_comments):
        print("DUPLICATE_EVENT=SKIPPED")
        return
    comment(repo, number, token,
            marker + "\n**GigaChat:** команда принята. Выполняю READ-ONLY анализ ветки " + ref + ".")
    sha, files, missing, excluded = read_files(ref, files_wanted)
    if not files:
        raise ValueError("Не найдено доступных текстовых файлов. Проверь ветку и раздел «Файлы для анализа».")
    auth_key = os.environ.get("GIGACHAT_AUTH_KEY", "")
    if not auth_key:
        raise ValueError("Не задан Secret GIGACHAT_AUTH_KEY.")
    tls = ssl.create_default_context(cafile=os.environ["GIGACHAT_CA_BUNDLE"])
    auth = Request(
        "https://ngw.devices.sberbank.ru:9443/api/v2/oauth",
        data=urlencode({"scope": os.environ.get("GIGACHAT_SCOPE", "GIGACHAT_API_PERS")}).encode("ascii"),
        headers={"Content-Type": "application/x-www-form-urlencoded", "Accept": "application/json",
                 "RqUID": str(uuid.uuid4()), "Authorization": f"Basic {auth_key}",
                 "User-Agent": "NAGAPLAS-GigaChat-Bridge/1.1"},
        method="POST",
    )
    with urlopen(auth, timeout=30, context=tls) as response:
        access = json.load(response).get("access_token")
    if not access:
        raise ValueError("OAuth не вернул Access Token.")
    models = request_json(f"{GIGA}/v1/models", headers={"Authorization": f"Bearer {access}"}, context=tls)
    ids = [x.get("id") for x in models.get("data", []) if isinstance(x, dict) and x.get("id")]
    preferred = os.environ.get("GIGACHAT_MODEL", "")
    if preferred and preferred not in ids:
        raise ValueError("GIGACHAT_MODEL отсутствует в каталоге доступных моделей.")
    model = preferred or ("GigaChat" if "GigaChat" in ids else (ids[0] if ids else ""))
    if not model:
        raise ValueError("Каталог GigaChat не содержит моделей.")
    context = "\n\n".join("===== FILE: " + p + " =====\n" + t for p, t in files)
    file_manifest = "\n".join("- " + p for p, _ in files)
    task_instruction = (
        "Проведи аудит нормативного контракта как частичной партии. Оцени внутреннюю полноту, непротиворечивость, математику, "
        "предпосылки и доказательства самого текста. Не требуй код для аудита контракта. Не делай вывод о реализации, если код не передан."
        if mode == "contract_review" else
        "Проведи анализ текущей реализации относительно задания Issue. Для каждого дефекта укажи path:line-line, ожидаемое и фактическое "
        "поведение, влияние, воспроизводимый сценарий и минимальную корректировку. Если файлы не содержат реализации, укажи, что аудит "
        "реализации невозможен."
    )
    user_text = (
        f"GitHub Issue #{number}: {issue_data.get('title', '')}\n\n"
        f"MODE: {mode}\n"
        "ЗАДАНИЕ ВЛАДЕЛЬЦА:\n"
        f"{issue_body}\n\nВЕТКА: {ref}\nCOMMIT: {sha}\n\n"
        f"ФАЙЛЫ, ФАКТИЧЕСКИ ПЕРЕДАННЫЕ МОДЕЛИ:\n{file_manifest}\n\n"
        f"СОДЕРЖИМОЕ ФАЙЛОВ С НУМЕРАЦИЕЙ СТРОК:\n{context}\n\n"
        f"{task_instruction} "
        "Перечисли подтверждённые факты, гипотезы, неизвестное, зависимости и недостающие источники. "
        "Не утверждай, что тесты запускались без доказательств."
    )
    prompt_tokens = count_tokens(access, model, system_prompt + "\n\n" + user_text, tls)
    if prompt_tokens is None:
        raise ValueError("GigaChat token-count API не вернул точное число токенов. Генерация отменена.")
    if prompt_tokens > MAX_PROMPT_TOKENS:
        raise ValueError(f"Контекст превышает лимит защиты {MAX_PROMPT_TOKENS} токенов: {prompt_tokens}. Уточни список файлов.")
    answer = request_json(
        f"{GIGA}/v1/chat/completions", "POST",
        {"model": model, "messages": [{"role": "system", "content": system_prompt},
                                      {"role": "user", "content": user_text}],
         "stream": False, "temperature": 0.1, "max_tokens": MAX_CONTRACT_OUTPUT_TOKENS if mode == "contract_review" else MAX_OUTPUT_TOKENS, "repetition_penalty": 1},
        {"Authorization": f"Bearer {access}"}, tls, timeout=180
    )
    choices = answer.get("choices") or []
    answer_text = (choices[0].get("message") or {}).get("content", "").strip() if choices else ""
    if not answer_text:
        raise ValueError("GigaChat вернул пустой ответ.")
    usage_first = answer.get("usage") or {}
    if mode == "contract_review":
        output_issues = contract_output_issues(answer_text, files)
        if output_issues:
            repair_user_text = (
                user_text + "\n\nКРИТИЧЕСКАЯ ПРОВЕРКА КАЧЕСТВА: предыдущий ответ не прошёл обязательную проверку ссылок. "
                "Перепиши отчёт целиком. Каждое finding с ID обязано содержать точную ссылку на строки в формате PART-NNN.md:СТРОКА-СТРОКА. "
                "Каждый реально переданный PART-файл должен быть процитирован. Не выдумывай номера строк: сверяй их только с переданным текстом. "
                "Не удаляй findings ради прохождения проверки. Если точная ссылка не подтверждается, пометь finding как UNKNOWN/UNDERSPECIFIED и объясни почему. "
                "\nОшибки предыдущего ответа: " + "; ".join(output_issues) +
                "\nПРЕДЫДУЩИЙ ОТВЕТ ДЛЯ ИСПРАВЛЕНИЯ:\n" + answer_text
            )
            repair_tokens = count_tokens(access, model, system_prompt + "\n\n" + repair_user_text, tls)
            if repair_tokens is None or repair_tokens > MAX_PROMPT_TOKENS:
                raise ValueError("CONTRACT_REVIEW_QUALITY_GATE: невозможно безопасно повторить ответ в лимите токенов.")
            repair = request_json(
                f"{GIGA}/v1/chat/completions", "POST",
                {"model": model, "messages": [{"role": "system", "content": system_prompt},
                                              {"role": "user", "content": repair_user_text}],
                 "stream": False, "temperature": 0.1,
                 "max_tokens": MAX_CONTRACT_OUTPUT_TOKENS, "repetition_penalty": 1},
                {"Authorization": f"Bearer {access}"}, tls, timeout=180
            )
            repair_choices = repair.get("choices") or []
            answer_text = (repair_choices[0].get("message") or {}).get("content", "").strip() if repair_choices else ""
            if not answer_text:
                raise ValueError("CONTRACT_REVIEW_QUALITY_GATE: повторный ответ пуст.")
            remaining_issues = contract_output_issues(answer_text, files)
            if remaining_issues:
                raise ValueError("CONTRACT_REVIEW_QUALITY_GATE: " + "; ".join(remaining_issues))
            repair_usage = repair.get("usage") or {}
            usage = {
                key: (usage_first.get(key, 0) if isinstance(usage_first.get(key, 0), int) else 0)
                     + (repair_usage.get(key, 0) if isinstance(repair_usage.get(key, 0), int) else 0)
                for key in ("prompt_tokens", "completion_tokens", "total_tokens")
            }
            prompt_tokens += repair_tokens
        else:
            usage = usage_first
    else:
        usage = usage_first
    missing_list = "\n".join("- " + p for p in missing) or "- Нет"
    excluded_list = "\n".join("- " + p for p in excluded) or "- Нет"
    report = (
        marker + "\n## GigaChat: результат инженерного анализа\n\n"
        f"**Режим:** {mode}  \n**Модель:** {model}  \n**Ветка:** {ref}  \n**Commit:** {sha}  \n"
        f"**Файлов передано:** {len(files)}  \n**Входные токены:** {prompt_tokens} (API /tokens/count)  \n"
        f"**Фактический usage:** prompt {usage.get('prompt_tokens', 'UNKNOWN')}, "
        f"completion {usage.get('completion_tokens', 'UNKNOWN')}, total {usage.get('total_tokens', 'UNKNOWN')}\n\n"
        f"### Анализ\n\n{answer_text}\n\n### Переданные файлы\n{file_manifest}\n\n"
        f"### Запрошенные, но не найденные файлы\n{missing_list}\n\n### Исключённые файлы\n{excluded_list}\n\n"
        "_READ-ONLY: репозиторий не изменялся. Выводы относятся только к указанному commit и перечисленным файлам._"
    )
    if len(report) > 60000:
        report = report[:59000] + "\n\n[Ответ сокращён до лимита комментария GitHub.]"
    comment(repo, number, token, report)
    print(f"GIGACHAT=PASS; issue={number}; model={model}; source_sha={sha}; files={len(files)}")
    print("TOKEN_USAGE=" + json.dumps(usage, ensure_ascii=False, sort_keys=True))


def error_name(exc):
    if isinstance(exc, HTTPError):
        return "HTTP " + str(exc.code)
    if isinstance(exc, URLError):
        return "network/TLS " + type(exc.reason).__name__
    return type(exc).__name__


if __name__ == "__main__":
    try:
        if sys.argv[1:] == ["--check-trigger"]:
            event = event_data()
            write_trigger_output(is_authorized_trigger(
                event, os.environ.get("GITHUB_EVENT_NAME", ""), os.environ.get("GITHUB_REPOSITORY", "")
            ))
        else:
            main()
    except Exception as exc:
        print("GIGACHAT=FAIL; error=" + error_name(exc))
        try:
            event = event_data()
            number = (event.get("issue") or {}).get("number")
            repo = os.environ.get("GITHUB_REPOSITORY", "")
            token = os.environ.get("GITHUB_TOKEN", "")
            if number and repo and token:
                comment(repo, number, token,
                        "**GigaChat Bridge: ошибка выполнения.**\n\nТип ошибки: "
                        + error_name(exc) + ". Секреты и тела ответов API не публикуются.")
        except Exception:
            pass
        raise
