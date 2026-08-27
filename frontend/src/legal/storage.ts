export const COOKIE_NOTICE_KEY = "hostely.cookieNotice";
export const COOKIE_NOTICE_VALUE = "v1";

export function hasAcknowledgedCookieNotice(): boolean {
  try {
    return localStorage.getItem(COOKIE_NOTICE_KEY) === COOKIE_NOTICE_VALUE;
  } catch {
    return true;
  }
}

export function acknowledgeCookieNotice(): void {
  localStorage.setItem(COOKIE_NOTICE_KEY, COOKIE_NOTICE_VALUE);
}
