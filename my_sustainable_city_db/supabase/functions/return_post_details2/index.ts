import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { serve } from "https://deno.land/std/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req) => {
  // Client 1: verify the user's JWT only
  const authClient = createClient(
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

  // default values for longitude and latitude
  const DEFAULT_LATITUDE = 54.966667;
  const DEFAULT_LONGITUDE = -1.600000;

  // set to default values
  let latitude = DEFAULT_LATITUDE;
  let longitude = DEFAULT_LONGITUDE;

  // range for location filter
  const latitude_range = 0.09;
  const longitude_range = 0.15;

  // Get the authenticated user
  const {
    data: { user },
    error: userError
  } = await authClient.auth.getUser()

  if (userError || !user) {
    return new Response("Unauthorized", { status: 401 })
  }

  const userId = user.id;

  // Fetch the user's role and username
  var { data: userData, error: roleError } = await adminClient
    .from("users")
    .select("role")
    .eq("user_id", userId)
    .single()

  var role = userData.role;

  if (roleError || !role) {
    role = "user";
  }

  // Read JSON from call
  const body = await req.json().catch(() => ({}));
  var user_latitude = body?.latitude ?? latitude;
  var user_longitude = body?.longitude ?? longitude;
  var post_id = body?.post_id ?? null;

  // declaring varaibles
  let posts = null;
  let postError = null;

  // user location set to default on invalid location values
  const isInvalidLocation =
    user_latitude < -90 ||
    user_latitude > 90 ||
    user_longitude < -180 ||
    user_longitude > 180;

  if (isInvalidLocation) {
    user_latitude = latitude;
    user_longitude = longitude;
  }

if (post_id === null) {
  const { data, error } = await adminClient
    .from("posts")
    .select("*");

  posts = data;
  postError = error; 
} 
else {
  const { data, error } = await adminClient
    .from("posts")
    .select("*")
    .eq("post_id", post_id);

  posts = data;
  postError = error;
}

  if (postError) {
    return new Response(JSON.stringify({ error: postError.message }), {
      status: 500,
    });
  }

  const results: any[] = [];

  for (const post of posts) {
    const post_id = post.post_id;

    // Likes
    const { data: likes } = await adminClient
      .from("post_likes")
      .select("post_id")
      .eq("post_id", post_id);

    const like_count = likes?.length ?? 0;

    // Comments
    const { data: comments } = await adminClient
      .from("comments")
      .select("post_id")
      .eq("post_id", post_id);

    const comment_count = comments?.length ?? 0;

    // Tags
    const { data: tag_ids } = await adminClient
      .from("post_tags")
      .select("tag_id")
      .eq("post_id", post_id);

    const { data: tags } = await adminClient
      .from("tags")
      .select("name")
      .in(
        "tag_id",
        tag_ids?.map((t) => t.tag_id) ?? []
      );

    // Images
    const { data: images } = await adminClient
      .from("post_images")
      .select("url, uploaded_at, caption")
      .eq("post_id", post_id);

    // Location
    var location = null
    latitude = DEFAULT_LATITUDE;
    longitude = DEFAULT_LONGITUDE;
    let has_location = false;

    if (post.has_location){
      const { data: loc } = await adminClient
        .from("locations")
        .select("latitude, longitude")
        .eq("post_id", post_id)
        .single();

        if (loc !== null){        
          location = loc
          latitude = location.latitude;
          longitude = location.longitude;
          has_location = true;
      }
    }

    const user_id = post.author_id;

    const { data: username } = await adminClient
      .from("users")
      .select("username")
      .eq("user_id", user_id)
      .single();

    console.log(username);

    // User filtering
    if (role === "user" && post.status !== "approved") {
      continue;
    }

    // Location filtering
    let inRange = false;
    if (!has_location) {
      inRange = true;
    }
    else {
      inRange = Math.abs(latitude - user_latitude) <= latitude_range && Math.abs(longitude - user_longitude) <= longitude_range;
    }

    if (!inRange) continue;

    // Add to results array
    results.push({
      post,
      like_count,
      comment_count,
      tags,
      images,
      location,
      username,
    });
  }

  return new Response(JSON.stringify(results), {
    status: 200,
    headers: { "Content-Type": "application/json" },
  });
});