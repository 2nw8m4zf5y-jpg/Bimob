import copy
import unittest
from scripts.validate_m2_candidate_ids import validate_document


def fixture():
    return {
        "candidate_unique_ids_extracted": 1,
        "occurrence_count": 1,
        "source_hashes": {"CS-01": {"sha256": "a" * 64}},
        "candidate_ids": [{
            "test_id": "TEST.AI.SAFETY.001",
            "source_refs": ["CS-01"],
            "matches_canonical_test_id_pattern": True,
            "occurrences": [{
                "source_id": "CS-01",
                "section_or_line": "line 1",
                "context_snippet": "Test ref: TEST.AI.SAFETY.001"
            }]
        }]
    }


class CandidateDiscoveryValidatorTests(unittest.TestCase):
    def test_valid_document(self):
        self.assertEqual(validate_document(fixture()), [])

    def test_duplicate_test_id_fails(self):
        data = fixture()
        data["candidate_ids"].append(copy.deepcopy(data["candidate_ids"][0]))
        data["candidate_unique_ids_extracted"] = 2
        data["occurrence_count"] = 2
        self.assertTrue(any("duplicate test_id" in e for e in validate_document(data)))

    def test_empty_occurrences_fails(self):
        data = fixture()
        data["candidate_ids"][0]["occurrences"] = []
        data["occurrence_count"] = 0
        self.assertTrue(any("occurrences must be non-empty" in e for e in validate_document(data)))

    def test_candidate_count_mismatch_fails(self):
        data = fixture()
        data["candidate_unique_ids_extracted"] = 2
        self.assertTrue(any("candidate_unique_ids_extracted" in e for e in validate_document(data)))

    def test_bad_sha256_fails(self):
        data = fixture()
        data["source_hashes"]["CS-01"]["sha256"] = "not-a-hash"
        self.assertTrue(any("SHA-256" in e for e in validate_document(data)))

    def test_pattern_flag_mismatch_fails(self):
        data = fixture()
        data["candidate_ids"][0]["matches_canonical_test_id_pattern"] = False
        self.assertTrue(any("canonical pattern" in e for e in validate_document(data)))

    def test_missing_locator_fails(self):
        data = fixture()
        data["candidate_ids"][0]["occurrences"][0]["section_or_line"] = ""
        self.assertTrue(any("section_or_line" in e for e in validate_document(data)))


if __name__ == "__main__":
    unittest.main()
