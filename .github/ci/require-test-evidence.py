"""Fail closed if a required backend check didn't execute successfully."""
from pathlib import Path
import xml.etree.ElementTree as ET

services = Path("services")
required = {
    "auth-ms": {
        "ru.ci_trainee.authms.AuthMsApplicationTests": {"contextLoads"},
        "ru.ci_trainee.authms.service.AuthServiceTest": {
            "login_ShouldReturnJwtResponse_WhenCredentialsValid",
            "login_ShouldThrowUserNotFoundException_WhenUserInactive",
            "login_ShouldThrowBadCredentials_WhenAuthenticationFails",
            "refresh_ShouldReturnNewTokens_WhenRefreshTokenValid",
        },
    },
    "rag-workspace-ms": {
        "com.hustle.rag_workspace_ms.repository.VectorStoreRepositoryPostgresTest": {
            "returnsOnlyActiveProcessedSourcesInTheRequestedWorkspace",
        },
        "com.hustle.rag_workspace_ms.gateway.impl.AiGatewayImplTest": {
            "emitsMessagesArrayAndReturnsAssistantContent",
            "rejectsEmptyResponseWithoutInventingAnAnswer",
        },
        "com.hustle.rag_workspace_ms.service.domain.impl.LlmServiceTest": {
            "returnsTheActualProviderAnswerForShortPrompts",
            "answersWithoutCallingTheProviderWhenThereIsNoContext",
        },
    },
}
for service, suites in required.items():
    folder = services / service / "build/test-results/test"
    for name, needed in suites.items():
        path = folder / f"TEST-{name}.xml"
        suite = ET.parse(path).getroot()
        passed = {case.attrib["name"].removesuffix("()") for case in suite.findall("testcase")
                  if all(case.find(kind) is None for kind in ("failure", "error", "skipped"))}
        if missing := needed - passed:
            raise SystemExit(f"Required checks not green in {service}: {', '.join(sorted(missing))}")
    print(f"{service}: {sum(map(len, suites.values()))} required checks actually passed")
print("Optional tests requiring a real Ollama are not claimed by this CI job.")
