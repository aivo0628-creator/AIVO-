import { timingSafeEqual } from "node:crypto";

export function hasValidBearerToken(request, expectedToken) {
  if (typeof expectedToken !== "string" || expectedToken.length < 32) {
    return false;
  }

  const authorization = request.headers.authorization;
  if (typeof authorization !== "string") {
    return false;
  }

  const match = /^Bearer\s+(.+)$/i.exec(authorization);
  if (!match) {
    return false;
  }

  const received = Buffer.from(match[1], "utf8");
  const expected = Buffer.from(expectedToken, "utf8");
  if (received.length !== expected.length) {
    return false;
  }

  return timingSafeEqual(received, expected);
}
