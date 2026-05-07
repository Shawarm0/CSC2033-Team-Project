import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { serve } from "https://deno.land/std/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req) => {
  // Client 1: verify the user's JWT only
  const supabase = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_ANON_KEY")!,
    {
      global: { headers: { Authorization: req.headers.get("Authorization")! } }
    }
  );

  // Client 2: admin client — bypasses RLS
  const adminClient = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!
  );

  // Get the authenticated user
  const {
    data: { user },
    error: userError
  } = await supabase.auth.getUser()

  if (userError || !user) {
    return new Response("Unauthorized", { status: 401 })
  }

  const userId = user.id;

  // Fetch the user's role
  const { data: userRole, error: roleError } = await adminClient
    .from("users")
    .select("role")
    .eq("user_id", userId)
    .single()

  var role = userRole.role;

  if (roleError || !role) {
    role = "user";
  }

  // Check if the user is a mod
  if (role !== "mod") {
    return new Response("Forbidden: not a mod", { status: 403 })
  }

  // Read JSON from call
  const body = await req.json().catch(() => ({}));
  const post_id = body?.post_id ?? null;
  const outcome = body?.outcome ?? null;

    const { data, error } = await adminClient
      .from("posts")
      .update({ status: outcome })
      .eq("post_id", post_id)
      .select()
      .single();

  if (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
    });
  }

    return new Response(JSON.stringify({ success: true, data }), {
      status: 200,
    });
});
