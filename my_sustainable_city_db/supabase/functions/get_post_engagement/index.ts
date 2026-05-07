import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req) => {
  try {
    if (req.method !== "POST") {
      return new Response(
        JSON.stringify({ error: "Method not allowed" }),
        {
          status: 405,
          headers: { "Content-Type": "application/json" },
        }
      );
    }

    const body = await req.json().catch(() => ({}));
    const post_id = body?.post_id;

    if (!post_id) {
      return new Response(
        JSON.stringify({ error: "post_id is required" }),
        {
          status: 400,
          headers: { "Content-Type": "application/json" },
        }
      );
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const supabaseKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");

    if (!supabaseUrl || !supabaseKey) {
      throw new Error("Missing Supabase environment variables");
    }

    const supabase = createClient(supabaseUrl, supabaseKey);

    const { data: comments, error: commentsError } = await supabase
      .from("comments")
      .select("comment_id, author_id, content, created_at")
      .eq("post_id", post_id)
      .order("created_at", { ascending: false });

    if (commentsError) throw commentsError;

    const commentsArray = comments ?? [];
    const commentIds = commentsArray.map((comment) => comment.comment_id);
    const authorIds = [...new Set(commentsArray.map((comment) => comment.author_id))];

    let usersMap: Record<string, string | null> = {};

    if (authorIds.length > 0) {
      const { data: users, error: usersError } = await supabase
        .from("users")
        .select("user_id, username")
        .in("user_id", authorIds);

      if (usersError) throw usersError;

      usersMap = Object.fromEntries(
        (users ?? []).map((user) => [user.user_id, user.username])
      );
    }

    let commentLikes: { comment_id: string }[] = [];

    if (commentIds.length > 0) {
      const { data: likesData, error: likesError } = await supabase
        .from("comment_likes")
        .select("comment_id")
        .in("comment_id", commentIds);

      if (likesError) throw likesError;

      commentLikes = likesData ?? [];
    }

    const likeCounts: Record<string, number> = {};

    for (const like of commentLikes) {
      likeCounts[like.comment_id] = (likeCounts[like.comment_id] ?? 0) + 1;
    }

    const commentsWithDetails = commentsArray.map((comment) => ({
      comment_id: comment.comment_id,
      author_id: comment.author_id,
      username: usersMap[comment.author_id] ?? null,
      content: comment.content,
      created_at: comment.created_at,
      comment_likes_count: likeCounts[comment.comment_id] ?? 0,
    }));

    return new Response(
      JSON.stringify({
        post_id,
        comments_count: commentsArray.length,
        comments: commentsWithDetails,
      }),
      {
        status: 200,
        headers: { "Content-Type": "application/json" },
      }
    );
  } catch (error) {
    return new Response(
      JSON.stringify({
        error: error instanceof Error ? error.message : "Unknown error",
      }),
      {
        status: 500,
        headers: { "Content-Type": "application/json" },
      }
    );
  }
});