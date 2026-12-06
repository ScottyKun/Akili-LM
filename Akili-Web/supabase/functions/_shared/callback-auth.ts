export function isAuthorizedCallbackRequest(request: Request): boolean {
  const serviceRoleKey = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')
  if (!serviceRoleKey) {
    throw new Error('SUPABASE_SERVICE_ROLE_KEY environment variable not set')
  }

  const authorization = request.headers.get('Authorization')
  return authorization === `Bearer ${serviceRoleKey}` || authorization === serviceRoleKey
}
