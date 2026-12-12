import { localizeDisplayData } from "../i18n/vi.js";
let csrf = null;
async function send(
  path,
  options = {},
  prefix = "/api/auth",
  timeoutMs = 15000,
) {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await fetch(`${prefix}${path}`, {
      credentials: "same-origin",
      ...options,
      signal: controller.signal,
    });
    const data =
      response.status === 204 ? null : await response.json().catch(() => null);
    if (!response.ok) {
      const error = new Error(
        data?.message ||
          "Chưa thể kết nối dịch vụ tài khoản. Vui lòng thử lại sau.",
      );
      error.status = response.status;
      throw error;
    }
    // Chuẩn hóa nhãn danh mục cũ khi hiển thị; không thay request hoặc mã nghiệp vụ.
    return localizeDisplayData(data);
  } catch (error) {
    if (error.status) throw error;
    throw new Error(
      "Không kết nối được dịch vụ tài khoản. Vui lòng kiểm tra kết nối và thử lại.",
    );
  } finally {
    window.clearTimeout(timeout);
  }
}
async function post(path, data, retry = true) {
  csrf ||= await send("/csrf");
  try {
    return await send(path, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify(data || {}),
    });
  } catch (error) {
    if (error.status === 403 && retry) {
      csrf = null;
      return post(path, data, false);
    }
    throw error;
  }
}
export const authApi = {
  me: () => send("/me"),
  register: (data) => post("/register", data),
  async login(data) {
    const user = await post("/login", data);
    csrf = null;
    return user;
  },
  async logout() {
    await post("/logout");
    csrf = null;
  },
  forgot: (email) =>
    post("/forgot-password", {
      email,
    }),
  reset: (token, password) =>
    post("/reset-password", {
      token,
      password,
    }),
};
export async function api(path, method = "GET", body, timeoutMs = 15000) {
  try {
    const options = {
      method,
    };
    if (!["GET", "HEAD"].includes(method)) {
      // Fresh masked token follows the current session, including after role changes.
      const token = await send("/csrf");
      options.headers = {
        "Content-Type": "application/json",
        [token.headerName]: token.token,
      };
      if (body !== undefined) options.body = JSON.stringify(body);
    }
    return await send(path, options, "/api", timeoutMs);
  } catch (error) {
    if ([401, 403].includes(error.status))
      window.dispatchEvent(new Event("aerova:session-check"));
    throw error;
  }
}
