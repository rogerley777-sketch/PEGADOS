import unittest, time
from agent_runtime import AgentToolbox, Approval, Risk, ToolDenied, ToolSpec, arguments_digest

class AgentToolboxTests(unittest.TestCase):
    def setUp(self):
        self.calls = []
        self.read = ToolSpec("status.read", "Read local status", Risk.READ_ONLY,
                             lambda args: {"status": "ok"})
        self.change = ToolSpec("config.change", "Change a setting", Risk.CHANGE,
                               lambda args: self.calls.append(dict(args)) or {"changed": True})
        self.critical = ToolSpec("system.erase", "Critical operation", Risk.CRITICAL,
                                 lambda args: {"erased": True})
        self.toolbox = AgentToolbox([self.read, self.change, self.critical])

    def test_read_only_tool_runs_without_approval(self):
        self.assertEqual(self.toolbox.invoke("status.read", {}), {"status": "ok"})

    def test_change_requires_exact_approval(self):
        with self.assertRaises(ToolDenied):
            self.toolbox.invoke("config.change", {"mode": "safe"})
        self.assertEqual(self.calls, [])

    def test_matching_approval_allows_change(self):
        args = {"mode": "safe"}
        grant = Approval("config.change", arguments_digest(args), "founder",
                         time.time() + 30, "approval-001")
        self.assertEqual(self.toolbox.invoke("config.change", args, approval=grant), {"changed": True})
        self.assertEqual(len(self.calls), 1)

    def test_approval_cannot_be_reused_for_different_arguments(self):
        args = {"mode": "safe"}
        grant = Approval("config.change", arguments_digest(args), "founder",
                         time.time() + 30, "approval-002")
        with self.assertRaises(ToolDenied):
            self.toolbox.invoke("config.change", {"mode": "unsafe"}, approval=grant)

    def test_approval_is_one_time_use(self):
        args = {"mode": "safe"}
        grant = Approval("config.change", arguments_digest(args), "founder",
                         time.time() + 30, "approval-once")
        self.toolbox.invoke("config.change", args, approval=grant)
        with self.assertRaises(ToolDenied):
            self.toolbox.invoke("config.change", args, approval=grant)

    def test_critical_tools_are_blocked(self):
        grant = Approval("system.erase", arguments_digest({}), "founder",
                         time.time() + 30, "approval-003")
        with self.assertRaises(ToolDenied):
            self.toolbox.invoke("system.erase", {}, approval=grant)

    def test_unknown_tool_is_blocked(self):
        with self.assertRaises(ToolDenied):
            self.toolbox.invoke("shell.run", {"command": "id"})

    def test_decisions_are_audited(self):
        with self.assertRaises(ToolDenied):
            self.toolbox.invoke("config.change", {"mode": "safe"})
        self.assertEqual([e["decision"] for e in self.toolbox.audit.events()], ["approval_required"])

if __name__ == "__main__":
    unittest.main()
