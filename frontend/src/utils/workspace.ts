export function getWorkspacePath(roles: string[]): string {
  if (roles.includes('ADMIN')) return '/admin'
  if (roles.includes('SUPPORT_AGENT')) return '/support'
  if (roles.includes('CUSTOMER')) return '/customer'
  return '/login'
}
