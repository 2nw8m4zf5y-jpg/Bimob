#!/usr/bin/env python3
"""Read-only GigaChat issue runner for NAGAPLAS."""
import json, os, re, ssl, subprocess, uuid
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

API = "https://api.github.com"
GIGA = "https://api.giga.chat"
DEFAULT_REF = "feature/nagaplas-foundation-001"
MAX_FILES, MAX_FILE_CHARS, MAX_CONTEXT_CHARS = 100, 16000, 80000
MAX_PROMPT_TOKENS, MAX_OUTPUT_TOKENS = 28000, 3000
SYSTEM = (
    "Ты read-only инженерный аналитик NAGAPLAS. Используй только переданные материалы. "
    "Разделяй VERIFIED, REPORTED, INFERRED, HYPOTHESIS, UNDERSPECIFIED и UNKNOWN. "
    "Не выдумывай файлы, требования, тесты или результаты CI. Указывай точные пути. "
    "Не заявляй о внесении изменений. При нехватке контекста прямо укажи ограничения. "
    "Отвечай по-русски, структурированно и по существу."
)

def request_json(url, method="GET", payload=None, headers=None, context=None, timeout=60):
    data = None if payload is None else json.dumps(payload, ensure_ascii=False).encode("utf-8")
    h = {"Accept": "application/json", "User-Agent": "NAGAPLAS-GigaChat-Bridge/1.0"}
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

def target_ref(body):
    m = re.search(r"(?im)^\s*(?:branch|ветка)\s*:\s*([A-Za-z0-9._/-]+)\s*$", body or "")
    ref = m.group(1) if m else DEFAULT_REF
    if ref in ("main", "master") or ref.startswith("release/") or ".." in ref:
        raise ValueError("Для анализа укажи рабочую ветку, не main/master/release.")
    return ref

def requested_paths(body):
    m = re.search(r"(?ims)^#{1,4}\s*(?:файлы для анализа|files to analyze)\s*\n(.*?)(?=^#{1,4}\s|\Z)", body or "")
    if not m:
        return []
    result = []
    for line in m.group(1).splitlines():
        line = re.sub(r"^\s*[-*]\s*", "", line.strip()).strip(chr(96) + " ")
        if line and not line.startswith("http"):
            result.append(line)
    return list(dict.fromkeys(result))

def allowed(path):
    p = path.lower()
    parts = p.split("/")
    if any(x in {".git", "build", ".gradle", "node_modules", "vendor", "dist"} for x in parts):
        return False
    if any(x in p for x in ("secret", "credential", "keystore", "local.properties", ".env", "private_key", "password", "token", ".netrc", ".npmrc", "id_rsa")) or p.endswith("gradle.properties"):
        return False
    if p.endswith((".pem", ".key", ".p12", ".jks", ".keystore", ".png", ".jpg", ".jpeg", ".pdf", ".apk", ".aab", ".zip", ".jar", ".class", ".so", ".bin")):
        return False
    return p.endswith((".md", ".txt", ".csv", ".json", ".kt", ".kts", ".java", ".cpp", ".hpp", ".h", ".c", ".cmake", ".xml", ".yml", ".yaml", ".gradle"))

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
    subprocess.run(["git", "fetch", "--no-tags", "--depth=1", "origin", ref],
                   check=True, capture_output=True, text=True, timeout=90)
    sha = subprocess.run(["git", "rev-parse", "FETCH_HEAD"], check=True,
                         capture_output=True, text=True).stdout.strip()
    names = subprocess.run(["git", "ls-tree", "-r", "--name-only", sha], check=True,
                           capture_output=True, text=True).stdout.splitlines()
    known = set(names)
    missing = [p for p in wanted if p not in known]
    chosen = [p for p in wanted if p in known and allowed(p)] if wanted else sorted(
        (p for p in names if allowed(p)), key=lambda p: (priority(p), p)
    )[:MAX_FILES]
    result, total = [], 0
    for path in chosen:
        if len(result) >= MAX_FILES or total >= MAX_CONTEXT_CHARS:
            break
        data = subprocess.run(["git", "show", f"{sha}:{path}"], capture_output=True,
                              timeout=15).stdout
        if not data or b"\x00" in data:
            continue
        text = data.decode("utf-8", errors="replace")
        if len(text) > MAX_FILE_CHARS:
            text = text[:MAX_FILE_CHARS] + "\n[FILE TRUNCATED: per-file limit]"
        room = MAX_CONTEXT_CHARS - total
        if len(text) > room:
            text = text[:room] + "\n[FILE TRUNCATED: total context limit]"
        result.append((path, text))
        total += len(text)
    return sha, result, missing

def count_tokens(token, model, text, tls):
    result = request_json(
        f"{GIGA}/v1/tokens/count", "POST",
        {"model": model, "input": [text]},
        {"Authorization": f"Bearer {token}"}, tls
    )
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
    repo = os.environ["GITHUB_REPOSITORY"]
    token = os.environ["GITHUB_TOKEN"]
    issue = event.get("issue") or {}
    number = issue.get("number")
    if not number:
        raise ValueError("Не найден номер Issue.")
    body_command = (event.get("comment") or {}).get("body") or issue.get("body") or ""
    if "/gigachat analyze" not in body_command.lower():
        return
    issue_data = gh(repo, f"issues/{number}", token)
    issue_body = issue_data.get("body") or ""
    ref = target_ref(issue_body)
    files_wanted = requested_paths(issue_body)
    trigger = str((event.get("comment") or {}).get("id") or ((issue.get("id") or number).__str__() + "-" + str(issue.get("updated_at", ""))))
    marker = f"<!-- nagaplas-gigachat-run:{trigger} -->"
    old_comments = gh(repo, f"issues/{number}/comments?per_page=100", token)
    if isinstance(old_comments, list) and any(marker in (x.get("body") or "") for x in old_comments):
        print("DUPLICATE_EVENT=SKIPPED")
        return
    comment(repo, number, token, marker + "\n**GigaChat:** команда принята. Выполняю READ-ONLY анализ ветки " + ref + ".")
    sha, files, missing = read_files(ref, files_wanted)
    if not files:
        raise ValueError("Не найдено доступных текстовых файлов. Проверь ветку и раздел «Файлы для анализа».")
    auth_key = os.environ.get("GIGACHAT_AUTH_KEY", "")
    if not auth_key:
        raise ValueError("Не задан Secret GIGACHAT_AUTH_KEY.")
    ca = os.environ["GIGACHAT_CA_BUNDLE"]
    tls = ssl.create_default_context(cafile=ca)
    auth = Request(
        "https://ngw.devices.sberbank.ru:9443/api/v2/oauth",
        data=urlencode({"scope": os.environ.get("GIGACHAT_SCOPE", "GIGACHAT_API_PERS")}).encode("ascii"),
        headers={"Content-Type": "application/x-www-form-urlencoded", "Accept": "application/json",
                 "RqUID": str(uuid.uuid4()), "Authorization": f"Basic {auth_key}",
                 "User-Agent": "NAGAPLAS-GigaChat-Bridge/1.0"},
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
    user_text = (
        f"GitHub Issue #{number}: {issue_data.get('title','')}\n\n"
        f"ЗАДАНИЕ ИЗ ISSUE:\n{issue_body}\n\nКОМАНДА:\n{body_command}\n\n"
        f"ВЕТКА: {ref}\nCOMMIT: {sha}\n\nПЕРЕДАННЫЕ ФАЙЛЫ:\n{context}\n\n"
        "Подготовь инженерный анализ. Не выполняй изменения."
    )
    prompt_tokens = count_tokens(access, model, SYSTEM + "\n\n" + user_text, tls)
    if prompt_tokens is None:
        prompt_tokens = (len(SYSTEM) + len(user_text) + 3) // 4
        count_note = "оценка по символам"
    else:
        count_note = "API /tokens/count"
    if prompt_tokens > MAX_PROMPT_TOKENS:
        raise ValueError(f"Контекст превышает лимит защиты {MAX_PROMPT_TOKENS} токенов: {prompt_tokens}. Уточни список файлов.")
    answer = request_json(
        f"{GIGA}/v1/chat/completions", "POST",
        {"model": model, "messages": [{"role":"system","content":SYSTEM},
                                      {"role":"user","content":user_text}],
         "stream": False, "temperature": 0.1, "max_tokens": MAX_OUTPUT_TOKENS,
         "repetition_penalty": 1},
        {"Authorization": f"Bearer {access}"}, tls, timeout=180
    )
    choices = answer.get("choices") or []
    answer_text = (choices[0].get("message") or {}).get("content", "").strip() if choices else ""
    if not answer_text:
        raise ValueError("GigaChat вернул пустой ответ.")
    usage = answer.get("usage") or {}
    file_list = "\n".join("- " + p for p, _ in files)
    missing_list = "\n".join("- " + p for p in missing) or "- Нет"
    report = (
        marker + "\n## GigaChat: результат анализа\n\n"
        f"**Модель:** {model}  \n**Ветка:** {ref}  \n**Commit:** {sha}  \n"
        f"**Файлов передано:** {len(files)}  \n**Входные токены:** {prompt_tokens} ({count_note})  \n"
        f"**Фактический usage:** prompt {usage.get('prompt_tokens','UNKNOWN')}, "
        f"completion {usage.get('completion_tokens','UNKNOWN')}, total {usage.get('total_tokens','UNKNOWN')}\n\n"
        f"### Анализ\n\n{answer_text}\n\n### Переданные файлы\n{file_list}\n\n"
        f"### Запрошенные, но не найденные файлы\n{missing_list}\n\n"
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
