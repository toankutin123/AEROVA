import { useAuth } from "../../../shared/context/AuthContext.jsx";
import AssistantSession from "../../../shared/features/ai/AssistantWorkspace.jsx";
export { default as AssistantSession } from "../../../shared/features/ai/AssistantWorkspace.jsx";
export default function AssistantPage() {
  const { user } = useAuth();
  return <AssistantSession key={user.id} />;
}
