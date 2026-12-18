import { AccessVerificationError, verifyPassword } from "../api/request";
import { clearPassword, getPassword, redirectToAccess } from "./auth";

let verifiedPassword = "";
let passwordlessAccessVerified = false;

export async function ensureAccess(): Promise<boolean> {
  const password = getPassword();
  if (!password) {
    if (passwordlessAccessVerified) return true;
    try {
      await verifyPassword("");
      passwordlessAccessVerified = true;
      return true;
    } catch {
      redirectToAccess();
      return false;
    }
  }
  if (verifiedPassword === password) return true;
  try {
    await verifyPassword(password);
    verifiedPassword = password;
    return true;
  } catch (error) {
    if (password !== getPassword()) return false;
    if (error instanceof AccessVerificationError && error.statusCode === 401) {
      await clearPassword();
    } else {
      uni.showToast({ title: error instanceof Error ? error.message : "验证失败，请重试", icon: "none" });
    }
    verifiedPassword = "";
    redirectToAccess();
    return false;
  }
}

export function markAccessVerified(password: string): void {
  verifiedPassword = password;
  passwordlessAccessVerified = !password;
}

export function resetAccessVerification(): void {
  verifiedPassword = "";
  passwordlessAccessVerified = false;
}
