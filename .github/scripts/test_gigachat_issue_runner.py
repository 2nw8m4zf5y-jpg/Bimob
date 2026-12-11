import importlib.util
import pathlib
import unittest

MODULE_PATH = pathlib.Path(__file__).with_name("gigachat_issue_runner.py")
SPEC = importlib.util.spec_from_file_location("gigachat_issue_runner", MODULE_PATH)
runner = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(runner)


class ContractOutputGateTests(unittest.TestCase):
    def test_rejects_findings_without_line_citations(self):
        issues = runner.contract_output_issues(
            "## FINDINGS\n**ID: B01**\nProblem and consequence.",
            [("docs/audit/PART-001.md", "source")]
        )
        self.assertTrue(any("ссылки" in issue for issue in issues))
        self.assertTrue(any("B01" in issue for issue in issues))

    def test_accepts_exact_line_citation_for_each_finding_and_part(self):
        answer = "## FINDINGS\n**ID: B01**\nEvidence PART-001.md:18-22."
        self.assertEqual([], runner.contract_output_issues(
            answer, [("docs/audit/PART-001.md", "source")]
        ))

    def test_accepts_part_reference_without_md_extension(self):
        answer = "**ID: B01**\\nEvidence PART-001:18-22."
        self.assertEqual([], runner.contract_output_issues(
            answer, [("docs/audit/PART-001.md", "source")]
        ))

    def test_does_not_require_irrelevant_transmitted_parts_to_be_cited(self):
        answer = "**ID: B01**\nEvidence PART-003:10-15."
        self.assertEqual([], runner.contract_output_issues(answer, [
            ("docs/audit/PART-001.md", "one"),
            ("docs/audit/PART-002.md", "two"),
            ("docs/audit/PART-003.md", "three"),
            ("docs/audit/PART-004.md", "four")
        ]))

    def test_rejects_citation_to_untransmitted_part(self):
        answer = "**ID: B01**\nEvidence PART-005:10-15."
        issues = runner.contract_output_issues(answer, [("docs/audit/PART-001.md", "one")])
        self.assertTrue(any("непереданный файл" in issue for issue in issues))



    def test_rejects_citation_outside_source_line_range(self):
        issues = runner.contract_output_issues(
            "**ID: B01**\nEvidence PART-001.md:1-99.",
            [("docs/audit/PART-001.md", "0001 | one line\n0002 | second line")]
        )
        self.assertTrue(any("выходит за допустимые строки" in issue for issue in issues))

    def test_rejects_missing_requirement_ids_from_source_register(self):
        source = "\n".join([
            "0064 | ## 3. Реестр требований R-07…R-29",
            "0070 | | R-07 | JoinPriority |",
            "0071 | | R-08 | X-junction |",
            "0093 | ## 4. Mathematical review"
        ])
        answer = "\n".join([
            "## CLAUSE REGISTER",
            "| R-07 | JoinPriority | PROVEN | PART-001.md:70-70 |",
            "## FINDINGS",
            "**ID: B01**",
            "Problem PART-001.md:70-71"
        ])
        issues = runner.contract_output_issues(answer, [("PART-001.md", source)])
        self.assertTrue(any("R-08" in issue for issue in issues))

    def test_accepts_complete_requirement_register(self):
        source = "\n".join([
            "0064 | ## 3. Реестр требований R-07…R-29",
            "0070 | | R-07 | JoinPriority |",
            "0071 | | R-08 | X-junction |",
            "0093 | ## 4. Mathematical review"
        ])
        answer = "\n".join([
            "## CLAUSE REGISTER",
            "| R-07 | JoinPriority | PROVEN | PART-001.md:70-70 |",
            "| R-08 | X-junction | UNDERSPECIFIED | PART-001.md:71-71 |",
            "## FINDINGS",
            "**ID: B01**",
            "Problem PART-001.md:70-71"
        ])
        self.assertEqual([], runner.contract_output_issues(answer, [("PART-001.md", source)]))

class ModeSelectionTests(unittest.TestCase):
    def test_default_mode_preserves_implementation_review(self):
        self.assertEqual("implementation_review", runner.requested_mode("ordinary issue"))

    def test_contract_review_mode_is_explicit(self):
        self.assertEqual("contract_review", runner.requested_mode("GIGACHAT_MODE: contract_review"))

    def test_unknown_mode_is_rejected(self):
        with self.assertRaises(ValueError):
            runner.requested_mode("GIGACHAT_MODE: autonomous_development")

    def test_duplicate_mode_is_rejected(self):
        with self.assertRaises(ValueError):
            runner.requested_mode("GIGACHAT_MODE: contract_review\nGIGACHAT_MODE: implementation_review")


class TriggerTests(unittest.TestCase):
    def event(self, event_name, body, sender="2nw8m4zf5y-jpg", pull_request=False):
        issue = {"number": 27, "body": body}
        if pull_request:
            issue["pull_request"] = {"url": "https://api.github.com/repos/example/example/pulls/1"}
        event = {"sender": {"login": sender}, "issue": issue}
        if event_name == "issue_comment":
            event["comment"] = {"body": body, "id": 123}
        return event

    def test_exact_standalone_command_is_accepted_in_issue_body(self):
        event = self.event("issues", "Task description\n/gigachat analyze\nMore details")
        self.assertTrue(runner.is_authorized_trigger(event, "issues", "2nw8m4zf5y-jpg/Bimob"))

    def test_command_mentioned_in_prose_is_rejected(self):
        event = self.event("issue_comment", "Please run /gigachat analyze when ready.")
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_command_inside_markdown_fence_is_rejected(self):
        event = self.event("issue_comment", "Example:\n~~~text\n/gigachat analyze\n~~~")
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_shorter_fence_does_not_close_longer_fence(self):
        event = self.event("issue_comment", "Example:\n~~~~text\n~~~\n/gigachat analyze")
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_command_inside_html_comment_is_rejected(self):
        event = self.event("issue_comment", "Example:\n<!--\n/gigachat analyze\n-->")
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_quoted_command_is_rejected(self):
        event = self.event("issue_comment", "> /gigachat analyze")
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_non_owner_is_rejected(self):
        event = self.event("issue_comment", "/gigachat analyze", sender="someone-else")
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_pull_request_comment_is_rejected(self):
        event = self.event("issue_comment", "/gigachat analyze", pull_request=True)
        self.assertFalse(runner.is_authorized_trigger(event, "issue_comment", "2nw8m4zf5y-jpg/Bimob"))

    def test_unrelated_event_is_rejected(self):
        event = self.event("issue_comment", "/gigachat analyze")
        self.assertFalse(runner.is_authorized_trigger(event, "pull_request", "2nw8m4zf5y-jpg/Bimob"))


class SecretScannerTests(unittest.TestCase):
    def test_github_token_is_detected(self):
        sample = "token = 'ghp_" + ("A" * 36) + "'"
        self.assertIn("github_token", runner.secret_findings(sample))

    def test_generic_credential_assignment_is_detected(self):
        sample = "api_key = " + '"' + "AbCdEf" + "0123456789_XYZ" + '"'
        self.assertIn("credential_assignment", runner.secret_findings(sample))

    def test_private_key_marker_is_detected(self):
        self.assertIn("private_key", runner.secret_findings("-" * 5 + "BEGIN RSA PRIVATE KEY" + "-" * 5))

    def test_authorization_header_is_detected(self):
        sample = "Authorization: Bearer " + ("a" * 32)
        self.assertIn("authorization_header", runner.secret_findings(sample))

    def test_documented_placeholder_is_not_flagged(self):
        self.assertEqual([], runner.secret_findings('api_key = "YOUR_API_KEY"'))

    def test_github_secret_reference_is_not_flagged(self):
        self.assertEqual([], runner.secret_findings("password: secrets.DATABASE_PASSWORD"))

    def test_environment_lookup_is_not_flagged(self):
        self.assertEqual([], runner.secret_findings('token = os.environ.get("GIGACHAT_AUTH_KEY")'))

    def test_url_credentials_are_detected(self):
        sample = "https://user:" + "Password123456" + "@example.invalid/path"
        self.assertIn("url_credentials", runner.secret_findings(sample))

    def test_bare_token_assignment_is_detected(self):
        sample = "token = " + '"' + ("T" * 32) + '"'
        self.assertIn("credential_assignment", runner.secret_findings(sample))

    def test_runner_and_test_sources_do_not_contain_detectable_secrets(self):
        for path in (MODULE_PATH, pathlib.Path(__file__)):
            self.assertEqual([], runner.secret_findings(path.read_text(encoding="utf-8")), str(path))


class PathSafetyTests(unittest.TestCase):
    def test_path_traversal_is_rejected(self):
        self.assertFalse(runner.allowed("../.env"))
        self.assertFalse(runner.allowed("/tmp/secret.txt"))
        self.assertFalse(runner.allowed("docs/../secret.md"))

    def test_normal_document_is_allowed(self):
        self.assertTrue(runner.allowed("docs/ADR-006.md"))


if __name__ == "__main__":
    unittest.main()
