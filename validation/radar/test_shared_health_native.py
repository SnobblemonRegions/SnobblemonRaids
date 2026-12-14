"""Failure injection at the native harness's remote cleanup boundary. No Minecraft required."""
import unittest
from shared_health_native import finish_run


class Writer:
    def __init__(self, fails=False):
        self.fails = fails

    def write_text(self, *args, **kwargs):
        if self.fails:
            raise OSError("evidence disk unavailable")


class NativeCleanupTest(unittest.TestCase):
    expected = ["stopbattle First", "stopbattle Second", "cr worldboss stop"]

    def exercise(self, state_fails=False, write_fails=False, stop_fails=False):
        calls = []

        def command(text):
            calls.append(text)
            if stop_fails and text == self.expected[0]:
                raise OSError("first cleanup command unavailable")

        def read_state():
            if state_fails:
                raise OSError("diagnostic unavailable")
            return {"active": True}

        try:
            finish_run(command, read_state, {}, Writer(write_fails), ["First", "Second"], True)
        except OSError:
            pass
        return calls

    def test_state_failure_does_not_prevent_both_battles_and_event_cleanup(self):
        self.assertEqual(self.expected, self.exercise(state_fails=True))

    def test_evidence_failure_does_not_prevent_both_battles_and_event_cleanup(self):
        self.assertEqual(self.expected, self.exercise(write_fails=True))

    def test_one_stop_failure_does_not_prevent_peer_and_event_cleanup(self):
        self.assertEqual(self.expected, self.exercise(stop_fails=True))


if __name__ == "__main__":
    unittest.main()
