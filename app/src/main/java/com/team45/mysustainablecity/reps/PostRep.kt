package com.team45.mysustainablecity.reps

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.team45.mysustainablecity.data.classes.CommentResponse
import com.team45.mysustainablecity.data.classes.Moderation
import com.team45.mysustainablecity.utils.MapLocation
import com.team45.mysustainablecity.utils.Tag

import com.team45.mysustainablecity.data.classes.Post
import com.team45.mysustainablecity.data.classes.PostInfo
import com.team45.mysustainablecity.data.classes.toPost
import com.team45.mysustainablecity.data.remote.ChannelManager
import com.team45.mysustainablecity.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.PostgresAction
import io.ktor.client.call.body
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import android.content.Context
import android.net.Uri
import com.team45.mysustainablecity.data.classes.LocationInsert
import com.team45.mysustainablecity.data.classes.Image as PostImage
import com.team45.mysustainablecity.data.classes.Location as PostLocation
import com.team45.mysustainablecity.data.classes.PostDetails
import com.team45.mysustainablecity.data.classes.PostInsert
import com.team45.mysustainablecity.data.classes.PostTag
import com.team45.mysustainablecity.data.classes.PostTagInsert
import com.team45.mysustainablecity.data.classes.TagRow
import com.team45.mysustainablecity.data.classes.Username
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock


/**
 * Repository responsible for all post-related data operations.
 *
 * Manages the lifecycle of posts including fetching, creating, updating,
 * and deleting — as well as comments, likes, and image storage.
 *
 * Maintains a reactive [posts] list (raw [PostInfo] from the server) and a
 * derived [uiPosts] list (UI-ready [Post] objects). Realtime updates from
 * Supabase channels are handled via [initialisePostsChannel].
 */
class PostRep {

    private val client = SupabaseClientProvider.client

    /** Mutable list of raw post data from the server. */
    val posts = MutableStateFlow(emptyList<PostInfo>())

    private var lastLatitude: Double? = null
    private var lastLongitude: Double? = null

    private val _skipRealtimeUpdates = mutableSetOf<String>()

    /**
     * Marks a post ID so the next realtime update for that post is ignored.
     * Used after optimistic local updates to prevent the server echo from overwriting them.
     */
    fun skipNextRealtimeUpdate(postId: String) { _skipRealtimeUpdates.add(postId) }

    private val scope = CoroutineScope(Dispatchers.IO)

    /** Exposes the Supabase auth session status for observation. */
    val sessionFlow = client.auth.sessionStatus

    /** UI-facing post list, automatically derived from [posts] via [PostInfo.toPost]. */
    val uiPosts: StateFlow<List<Post>> = posts
        .map { it.map { postInfo -> postInfo.toPost() } }
        .stateIn(
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )


    val allPosts: List<Post> = listOf(

        // ── Quayside Bike Racks ──────────────────────────────────────────
        Post(
            id = "Quayside Bike Rack A",
            username = "cycleNewcastle",
            timeAgo = "3 hr. ago",
            title = "Quayside Bike Rack A",
            body = "Bike rack near the Quayside restaurants, 12 spaces available. Great spot for locking up before dinner!",
            likes = 142,
            comments = 18,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9686, -1.6094),
        ),
        Post(
            id = "Quayside Bike Rack B",
            username = "pedal_pete",
            timeAgo = "5 hr. ago",
            title = "Quayside Bike Rack B",
            body = "Bike rack outside the Pitcher & Piano, 8 spaces. Pending council sign-off — fingers crossed!",
            likes = 87,
            comments = 9,
            tags = listOf(Tag.BIKE_RACK, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9688, -1.6088),
        ),
        Post(
            id = "Quayside Bike Rack C",
            username = "twoWheelsTyne",
            timeAgo = "1 day ago",
            title = "Quayside Bike Rack C",
            body = "Temporary covered bike rack near the law courts, 20 spaces. Installed for summer — hope it stays!",
            likes = 210,
            comments = 34,
            tags = listOf(Tag.BIKE_RACK, Tag.TEMPORARY),
            position = LatLng(54.9684, -1.6099),
        ),
        Post(
            id = "Quayside Bike Rack D",
            username = "cycleNewcastle",
            timeAgo = "2 days ago",
            title = "Quayside Bike Rack D",
            body = "Bike rack near the Sage car park entrance, 16 spaces. Solid Sheffield stands.",
            likes = 95,
            comments = 7,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9690, -1.6102),
        ),
        Post(
            id = "Millennium Bridge Bike Rack",
            username = "quaysidecyclist",
            timeAgo = "4 hr. ago",
            title = "Millennium Bridge Bike Rack",
            body = "Bike rack at the north end of the Millennium Bridge, 10 spaces. Perfect before a riverside stroll.",
            likes = 176,
            comments = 22,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9682, -1.6012),
        ),

        // ── Quayside EV Chargers ─────────────────────────────────────────
        Post(
            id = "Quayside EV Charger 1",
            username = "evDriver_NE",
            timeAgo = "2 hr. ago",
            title = "Fast EV Charger on the Quayside",
            body = "Fast EV charging point, 2 bays, 50 kW. Both bays free when I visited this morning — brilliant!",
            likes = 305,
            comments = 41,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9685, -1.6091),
        ),
        Post(
            id = "Quayside EV Charger 2",
            username = "greenMotorist",
            timeAgo = "6 hr. ago",
            title = "Proposed EV Charger — Quayside",
            body = "Proposed standard EV charging point, 4 bays, 22 kW. Awaiting planning permission — please support it!",
            likes = 198,
            comments = 53,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9683, -1.6096),
        ),
        Post(
            id = "Quayside EV Charger 3",
            username = "evDriver_NE",
            timeAgo = "1 day ago",
            title = "Rapid Charger near Malmaison",
            body = "Rapid EV charger near the Malmaison hotel, 2 bays, 150 kW. Fastest on the Quayside by far.",
            likes = 412,
            comments = 67,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9687, -1.6080),
        ),
        Post(
            id = "BALTIC Car Park EV",
            username = "balticArtsGoer",
            timeAgo = "3 days ago",
            title = "EV Charging at BALTIC Car Park",
            body = "EV charging in the BALTIC car park, 6 bays, 22 kW. Really handy when visiting the gallery.",
            likes = 231,
            comments = 19,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.APPROVED),
            position = LatLng(54.9678, -1.6005),
        ),

        // ── Quayside Issues ──────────────────────────────────────────────
        Post(
            id = "Broken Cobblestones",
            username = "safetyFirst_NE",
            timeAgo = "1 hr. ago",
            title = "Broken Cobblestones — Trip Hazard!",
            body = "Several cobblestones loose near the Quayside walkway — a real trip hazard for pedestrians. Please fix ASAP.",
            likes = 876,
            comments = 134,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9689, -1.6075),
        ),
        Post(
            id = "Overflowing Bin",
            username = "tidyTyne",
            timeAgo = "2 hr. ago",
            title = "Overflowing Bin on the Quayside",
            body = "Public bin overflowing near the Quayside bar strip, reported multiple times. When will it be emptied?",
            likes = 541,
            comments = 88,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9686, -1.6082),
        ),

        // ── City Centre Issues ───────────────────────────────────────────
        Post(
            id = "Pothole on Grey Street",
            username = "cyclistNE1",
            timeAgo = "30 min. ago",
            title = "Dangerous Pothole on Grey Street",
            body = "Large pothole causing a hazard for cyclists near the Theatre Royal. I nearly came off my bike!",
            likes = 1030,
            comments = 576,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9748, -1.6140),
        ),
        Post(
            id = "Broken Street Light",
            username = "nightWalker_NCL",
            timeAgo = "4 hr. ago",
            title = "Broken Street Light — Grey Street",
            body = "Street light out on Grey Street junction. Temporary fix in place but the road feels unsafe after dark.",
            likes = 389,
            comments = 45,
            tags = listOf(Tag.ISSUE, Tag.TEMPORARY),
            position = LatLng(54.9751, -1.6135),
        ),
        Post(
            id = "Fly Tipping",
            username = "cleanNewcastle",
            timeAgo = "5 hr. ago",
            title = "Fly Tipping Behind Grainger Market",
            body = "Illegally dumped rubbish behind Grainger Market — bags of household waste left on the pavement.",
            likes = 720,
            comments = 102,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9745, -1.6148),
        ),
        Post(
            id = "Cracked Pavement",
            username = "accessibilityNow",
            timeAgo = "8 hr. ago",
            title = "Cracked Pavement Outside Grainger Market",
            body = "Cracked and uneven pavement slabs at the entrance. A real issue for wheelchair users and pushchairs.",
            likes = 634,
            comments = 79,
            tags = listOf(Tag.ISSUE, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9742, -1.6161),
        ),
        Post(
            id = "Graffiti on Monument",
            username = "heritageNE",
            timeAgo = "1 day ago",
            title = "Graffiti on Grey's Monument",
            body = "Graffiti on the base of the Monument plinth. Really disrespectful. Cleaning is scheduled but when?",
            likes = 492,
            comments = 63,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9752, -1.6130),
        ),
        Post(
            id = "Blocked Drain",
            username = "floodWatch_NCL",
            timeAgo = "2 days ago",
            title = "Blocked Drain on Grey Street",
            body = "Storm drain blocked with debris causing pooling after rain. The whole pavement floods when it rains hard.",
            likes = 308,
            comments = 37,
            tags = listOf(Tag.ISSUE),
            position = LatLng(54.9746, -1.6143),
        ),

        // ── City Centre EV / Bike ────────────────────────────────────────
        Post(
            id = "Eldon Square EV Hub",
            username = "EVshopper",
            timeAgo = "6 hr. ago",
            title = "EV Hub at Eldon Square",
            body = "EV charging hub in the Eldon Square car park, 8 bays, 50 kW. Charge while you shop — love it.",
            likes = 267,
            comments = 28,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.APPROVED),
            position = LatLng(54.9757, -1.6162),
        ),
        Post(
            id = "John Dobson St EV",
            username = "greenMotorist",
            timeAgo = "1 day ago",
            title = "Proposed EV Chargers — John Dobson St",
            body = "Proposed on-street EV chargers on John Dobson Street, 4 bays. Vote for it in the council survey!",
            likes = 183,
            comments = 31,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9754, -1.6145),
        ),
        Post(
            id = "Monument Bike Rack",
            username = "pedalNewcastle",
            timeAgo = "2 hr. ago",
            title = "Bike Rack Near Grey's Monument",
            body = "Sheffield stand bike rack near Grey's Monument, 20 spaces. Very central — use it every day.",
            likes = 158,
            comments = 14,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9753, -1.6133),
        ),
        Post(
            id = "Eldon Square Bike Rack",
            username = "cycleNewcastle",
            timeAgo = "3 hr. ago",
            title = "Covered Bike Rack at Eldon Square",
            body = "Covered bike rack outside Eldon Square's Percy Street entrance, 30 spaces. Stays dry even in the rain!",
            likes = 201,
            comments = 25,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9758, -1.6155),
        ),
        Post(
            id = "Grainger Street Bike Rack",
            username = "twoWheelsTyne",
            timeAgo = "5 hr. ago",
            title = "Proposed Bike Rack — Grainger Street",
            body = "Proposed new bike rack on Grainger Street. If approved there'll be space for 16 bikes. Please support it!",
            likes = 142,
            comments = 17,
            tags = listOf(Tag.BIKE_RACK, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9740, -1.6158),
        ),

        // ── Leazes / St James' ───────────────────────────────────────────
        Post(
            id = "Broken Fence",
            username = "parkFriend",
            timeAgo = "1 day ago",
            title = "Broken Fence at Leazes Park",
            body = "Fence along the Leazes Park perimeter is broken — repair request submitted but no update yet.",
            likes = 198,
            comments = 22,
            tags = listOf(Tag.ISSUE, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9791, -1.6220),
        ),
        Post(
            id = "Leazes Park",
            username = "parkLover",
            timeAgo = "2 hr. ago",
            title = "Such a Beautiful Park — Leazes!",
            body = "A beautiful Victorian park close to the city centre, perfect for a relaxing walk. Me and the kids went last night and it was the most fun we've had in ages!",
            likes = 400,
            comments = 239,
            tags = listOf(Tag.GREEN_SPACE, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9789, -1.6218),
        ),
        Post(
            id = "Leazes Park Pond",
            username = "wildlifeNCL",
            timeAgo = "6 hr. ago",
            title = "Wildlife Conservation at Leazes Pond",
            body = "Proposed wildlife conservation area around the pond. Awaiting council approval — the ducks are waiting too!",
            likes = 312,
            comments = 47,
            tags = listOf(Tag.GREEN_SPACE, Tag.AWAITING_APPROVAL),
            hasImage = true,
            position = LatLng(54.9793, -1.6211),
        ),
        Post(
            id = "Leazes Park Bike Rack",
            username = "cycleNewcastle",
            timeAgo = "4 hr. ago",
            title = "Bike Rack at Leazes Park Entrance",
            body = "Bike rack at the main entrance to Leazes Park, 14 spaces. Great for cycling to the park.",
            likes = 89,
            comments = 6,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9787, -1.6224),
        ),
        Post(
            id = "Leazes Park EV Bay",
            username = "evDriver_NE",
            timeAgo = "3 hr. ago",
            title = "Temporary EV Bay near Leazes Park",
            body = "Temporary EV charging bay installed near Leazes Park for the football season. Handy on match days!",
            likes = 156,
            comments = 20,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.TEMPORARY),
            position = LatLng(54.9785, -1.6228),
        ),
        Post(
            id = "New Cycle Lane",
            username = "saferStreetsNCL",
            timeAgo = "1 day ago",
            title = "New Protected Cycle Lane Approved!",
            body = "Approved protected cycle lane running alongside St James' Park. Great news for commuter cyclists.",
            likes = 523,
            comments = 88,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9756, -1.6218),
        ),
        Post(
            id = "St James' EV Bays",
            username = "greenMotorist",
            timeAgo = "5 hr. ago",
            title = "Proposed EV Bays at St James' Car Park",
            body = "Proposed EV charging bays in the St James' car park. Community consultation is ongoing — have your say!",
            likes = 247,
            comments = 39,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9758, -1.6214),
        ),
        Post(
            id = "St James' Park Litter",
            username = "cleanNewcastle",
            timeAgo = "2 hr. ago",
            title = "Litter Problem Near St James' on Match Days",
            body = "Persistent litter problem on the approach to St James' Park on match days. More bins needed urgently.",
            likes = 698,
            comments = 115,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9760, -1.6221),
        ),
        Post(
            id = "Gallowgate Green Space",
            username = "urbanGreenNCL",
            timeAgo = "8 hr. ago",
            title = "Proposed Pocket Park off Gallowgate",
            body = "Proposed pocket park on unused land off Gallowgate. Planning application submitted. Would be a lovely green corner!",
            likes = 374,
            comments = 58,
            tags = listOf(Tag.GREEN_SPACE, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9762, -1.6210),
        ),

        // ── Central Station ──────────────────────────────────────────────
        Post(
            id = "Central Station EV Hub",
            username = "evDriver_NE",
            timeAgo = "1 hr. ago",
            title = "New EV Hub Outside Central Station",
            body = "Approved EV charging hub outside Central Station, 10 bays. Perfect for visitors arriving by train.",
            likes = 445,
            comments = 72,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9684, -1.6178),
        ),
        Post(
            id = "Central Station Bike Shelter",
            username = "cycleNewcastle",
            timeAgo = "3 hr. ago",
            title = "Proposed Covered Bike Shelter at Central Station",
            body = "Proposed covered bike shelter for 50 bikes outside the station. Linking rail and cycling at last!",
            likes = 389,
            comments = 61,
            tags = listOf(Tag.BIKE_RACK, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9687, -1.6171),
        ),
        Post(
            id = "Station Road Roadworks",
            username = "commuterNCL",
            timeAgo = "30 min. ago",
            title = "Roadworks Outside Central Station",
            body = "Temporary road closure outside Central Station for utility works. Expected until end of month — allow extra time!",
            likes = 132,
            comments = 28,
            tags = listOf(Tag.ISSUE, Tag.TEMPORARY),
            position = LatLng(54.9682, -1.6183),
        ),
        Post(
            id = "Station Taxi Rank Issue",
            username = "accessibilityNow",
            timeAgo = "2 hr. ago",
            title = "Taxi Rank Blocking Pavement at Station",
            body = "Taxi rank blocking the pavement outside the station entrance. Serious accessibility concern for wheelchair users.",
            likes = 567,
            comments = 94,
            tags = listOf(Tag.ISSUE),
            position = LatLng(54.9680, -1.6175),
        ),
        Post(
            id = "Neville Street Bike Rack",
            username = "pedalNewcastle",
            timeAgo = "4 hr. ago",
            title = "Bike Rack on Neville Street",
            body = "Bike rack on Neville Street near the station exit, 18 spaces. Very handy for the morning commute.",
            likes = 112,
            comments = 8,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9683, -1.6168),
        ),

        // ── Ouseburn ─────────────────────────────────────────────────────
        Post(
            id = "Ouseburn Valley Green Space",
            username = "ouseburnTrust",
            timeAgo = "1 day ago",
            title = "Ouseburn Valley Green Space",
            body = "Community green space in the Ouseburn Valley, managed by the Ouseburn Trust. Volunteer days every Saturday!",
            likes = 487,
            comments = 76,
            tags = listOf(Tag.GREEN_SPACE, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9712, -1.5981),
        ),
        Post(
            id = "Ouseburn Bike Rack",
            username = "gig_cyclist",
            timeAgo = "5 hr. ago",
            title = "Bike Rack at the Cluny",
            body = "Bike rack outside the Cluny music venue, 8 spaces. Cycle to the gig — no parking stress!",
            likes = 203,
            comments = 27,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9715, -1.5976),
        ),
        Post(
            id = "Ouseburn Fly Tipping",
            username = "cleanNewcastle",
            timeAgo = "3 hr. ago",
            title = "Fly Tipping in Ouseburn",
            body = "Dumped mattresses and furniture near the Ouseburn river path. Really spoils the area — please report it!",
            likes = 634,
            comments = 101,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9708, -1.5990),
        ),
        Post(
            id = "Ouseburn EV Charger",
            username = "evDriver_NE",
            timeAgo = "6 hr. ago",
            title = "Proposed EV Charger — Ouseburn",
            body = "Proposed EV charger for the Ouseburn creative quarter car park, 4 bays. Great idea for the area!",
            likes = 171,
            comments = 23,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.AWAITING_APPROVAL),
            position = LatLng(54.9710, -1.5985),
        ),

        // ── Jesmond ──────────────────────────────────────────────────────
        Post(
            id = "Jesmond Dene Green Space",
            username = "deneDweller",
            timeAgo = "2 hr. ago",
            title = "Jesmond Dene — A Hidden Gem",
            body = "A beloved wooded dene running through Jesmond, maintained by the city council. The bluebells are out right now!",
            likes = 721,
            comments = 148,
            tags = listOf(Tag.GREEN_SPACE, Tag.APPROVED),
            hasImage = true,
            position = LatLng(54.9881, -1.5986),
        ),
        Post(
            id = "Jesmond Road EV Charger",
            username = "greenMotorist",
            timeAgo = "4 hr. ago",
            title = "On-Street EV Charger on Jesmond Road",
            body = "On-street EV charger on Jesmond Road, 2 bays, 7 kW. Perfect for overnight charging.",
            likes = 134,
            comments = 12,
            tags = listOf(Tag.ELECTRIC_CHARGER, Tag.APPROVED),
            position = LatLng(54.9842, -1.6041),
        ),
        Post(
            id = "Jesmond Metro Bike Rack",
            username = "metroAndBike",
            timeAgo = "1 hr. ago",
            title = "Covered Bike Rack at Jesmond Metro",
            body = "Covered bike rack at Jesmond Metro station, 24 spaces. Cycle and Metro combo — best commute in Newcastle.",
            likes = 298,
            comments = 33,
            tags = listOf(Tag.BIKE_RACK, Tag.APPROVED),
            position = LatLng(54.9839, -1.6038),
        ),
        Post(
            id = "Osborne Road Pothole",
            username = "cyclistNE1",
            timeAgo = "3 hr. ago",
            title = "Deep Pothole on Osborne Road",
            body = "Deep pothole on Osborne Road near the restaurant strip, reported by multiple residents. It's getting worse!",
            likes = 489,
            comments = 82,
            tags = listOf(Tag.ISSUE),
            hasImage = true,
            position = LatLng(54.9845, -1.6052),
        ),

        // ── Untagged landmarks (map-only, no feed entry needed) ──────────
        Post(
            id = "Tyne Bridge",
            username = "newcastleLocal",
            timeAgo = "",
            title = "Tyne Bridge",
            body = "The iconic green arch bridge spanning the River Tyne.",
            likes = 0,
            comments = 0,
            tags = emptyList(),
            position = LatLng(54.9679, -1.6051),
        ),
        Post(
            id = "Grey's Monument",
            username = "newcastleLocal",
            timeAgo = "",
            title = "Grey's Monument",
            body = "A tall column commemorating Earl Grey, the former Prime Minister.",
            likes = 0,
            comments = 0,
            tags = emptyList(),
            position = LatLng(54.9751, -1.6131),
        ),
        Post(
            id = "Newcastle Cathedral",
            username = "newcastleLocal",
            timeAgo = "",
            title = "Newcastle Cathedral",
            body = "The Cathedral Church of St Nicholas, a stunning medieval building in the heart of Newcastle.",
            likes = 0,
            comments = 0,
            tags = emptyList(),
            position = LatLng(54.9726, -1.6154),
        ),
        Post(
            id = "Grainger Market",
            username = "newcastleLocal",
            timeAgo = "",
            title = "Grainger Market",
            body = "A covered Victorian market in the city centre, one of the oldest in Europe.",
            likes = 0,
            comments = 0,
            tags = emptyList(),
            position = LatLng(54.9742, -1.6155),
        ),
    )

//    val allMapLocations: List<MapLocation> = allPosts.mapNotNull { post ->
//        post.position?.let { latLng ->
//            MapLocation(
//                name = post.id,
//                position = latLng,
//                tags = post.tags,
//                description = post.description,
//            )
//        }
//    }

    /** Map locations derived from posts that have a geographic position. */
    val liveMapLocations: StateFlow<List<MapLocation>> = uiPosts
        .map { postList ->
            postList.mapNotNull { post ->
                post.position?.let { latLng ->
                    MapLocation(
                        id = post.id,
                        name = post.title,
                        position = latLng,
                        tags = post.tags,
                        description = post.description,
                    )
                }
            }
        }
        .stateIn(
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private var channelInitialised = false

    /**
     * Subscribes to the Supabase realtime channel for the `posts` table.
     *
     * Handles INSERT, UPDATE, and DELETE events to keep [posts] synchronised
     * with the server. Idempotent — calling multiple times has no effect.
     */
    suspend fun initialisePostsChannel() {
        if (channelInitialised) return
        channelInitialised = true

        UserRep.getSelf() // Using this method to refresh the currentUser property
        val channel = ChannelManager.subscribeToPostsChannel()

        channel.collect { action ->
            when (action) {
                is PostgresAction.Insert -> {

                    val postId = action.record["post_id"]?.toString()?.trim('"')
                    Log.d("PostRep", "New post inserted: $postId")
                    if (postId != null) {
                        // Wait for tags and location inserts to complete before fetching,
                        // otherwise the edge function may return null due to missing JOIN rows.
                        delay(500)
                        val fullPost = fetchSinglePost(postId)
                        Log.d("PostRep", "Is fullPost null?: ${fullPost == null}")
                        if (fullPost != null && posts.value.none { it.post.postId == postId }) {
                            posts.value += fullPost
                            Log.d("PostRep", "Full post added")
                        }
                    }
                }

                is PostgresAction.Update -> {

                    val postId = action.record["post_id"]?.toString()?.trim('"')

                    if (postId != null && postId in _skipRealtimeUpdates) {
                        _skipRealtimeUpdates.remove(postId)
                        return@collect
                    }

                    val newStatus = action.record["status"]?.toString()?.trim('"')
                    val oldStatus = action.oldRecord["status"]?.toString()?.trim('"')


                    // Only approved posts are already fetched for users by the edge function accounting for roles
                    val becameApproved =
                        (oldStatus == "awaiting approval" || oldStatus == "rejected") &&
                                newStatus == "approved"

                    val becameHidden =
                        oldStatus == "approved" &&
                                (newStatus == "awaiting approval" || newStatus == "rejected")


                    Log.d("PostRep", "User role: ${UserRep.currentUser.value?.role}")

                    if (UserRep.currentUser.value == null) return@collect


                    val isModerator = UserRep.currentUser.value?.role == "mod"
                    if (postId == null) return@collect

                    // Remove post if it became hidden and user is not a moderator
                    if (becameHidden && !isModerator) {
                        posts.value = posts.value.filter { it.post.postId != postId }
                        return@collect
                    }
                    delay(500)

                    val fullPost = fetchSinglePost(postId)
                    Log.i("PostRep", "Post fetched: $fullPost")


                    if (fullPost != null) {

                        val list = posts.value.toMutableList()
                        val index = list.indexOfFirst { it.post.postId == postId }

                        if (index != -1) {
                            // Update existing post
                            list[index] = fullPost
                        } else if (isModerator || newStatus == "approved") {    // Checking status instead of checking for status change to account for other field (not status) being the update.
                            // Moderators add any missing post
                            // Users add only when it is approved
                            list.add(fullPost)
                        }
                        posts.value = list
                    }
                }

                is PostgresAction.Delete -> {

                    val postId = action.oldRecord["post_id"]?.toString()?.trim('"')
                    posts.value = posts.value.filter { it.post.postId != postId }

                }

                else -> Log.e("PostRep", "Unknown action: $action")
            }
        }
    }

    /**
     * Fetches all posts from the server and replaces the local [posts] list.
     *
     * Calls the `return_post_details2` edge function with optional user coordinates
     * so the server can enrich responses with distance data.
     *
     * @param latitude User's current latitude, or null if unknown.
     * @param longitude User's current longitude, or null if unknown.
     */
    suspend fun fetchAllPosts(latitude: Double?, longitude: Double?) {
        Log.d("PostRep", "fetchAllPosts, Role: ${UserRep.getSelf()?.role}")
        if (latitude != null) lastLatitude = latitude
        if (longitude != null) lastLongitude = longitude

        val body = buildJsonObject {
            put("latitude", latitude)
            put("longitude", longitude)
        }

        val response = client.functions.invoke(
            "return_post_details2",
            body = body
        )
        Log.d("PostRep", "fetchAllPosts response: $response")
        val data = response.body<List<PostInfo>>()

        Log.i("PostRep", "Posts fetched: $data")
        posts.value = data
    }


    /**
     * Fetches all comments for a given post from the `get_post_engagement` edge function.
     *
     * @param postId The post to retrieve comments for.
     * @return The [CommentResponse] containing comments and count, or null on failure.
     */
    suspend fun fetchCommentsForPost(postId: String): CommentResponse? {
        return try {
            val response = client.functions.invoke(
                "get_post_engagement",
                body = mapOf("post_id" to postId)
            )
            response.body<CommentResponse>()
        } catch (e: Exception) {
            Log.e("PostRep", "Failed to fetch comments for $postId: $e")
            null
        }
    }


    /**
     * Fetches a single post by ID with up to 3 retry attempts.
     *
     * @return The [PostInfo] if found, or null after all retries are exhausted.
     */
    private suspend fun fetchSinglePost(postId: String): PostInfo? {
        Log.d("PostRep", "fetchSinglePost, Role: ${UserRep.currentUser.value?.role}")

        repeat(3) { attempt ->
            try {
                val response = client.functions.invoke(
                    "return_post_details2",
                    body = buildJsonObject {
                        put("post_id", postId)
                        put("latitude", lastLatitude)
                        put("longitude", lastLongitude)
                    }
                )
                val result = response.body<List<PostInfo>>().firstOrNull()
                if (result != null) return result
                Log.w("PostRep", "fetchSinglePost returned null (attempt ${attempt + 1}/3)")
                if (attempt < 2) delay(1000L * (attempt + 1))
            } catch (e: Exception) {
                Log.e("PostRep", "Failed to fetch post $postId (attempt ${attempt + 1}/3): $e")
                if (attempt < 2) delay(1000L * (attempt + 1))
            }
        }
        return null
    }

    /**
     * Updates a post's moderation status and records the moderation action.
     *
     * Also creates an alert for the post author notifying them of the decision.
     *
     * @param postId The post to update.
     * @param status New status value (e.g. "approved", "rejected", "awaiting approval").
     * @param moderation Optional moderation record to insert into `moderation_actions`.
     */
    suspend fun updatePostStatus(postId: String, status: String, moderation: Moderation?) {
        try {
            client.functions.invoke(
                "update_post_status",
                buildJsonObject {
                    put("post_id", postId)
                    put("outcome", status)
                }
            )
            if (moderation != null){
                client
                    .from("moderation_actions")
                    .insert(
                        buildJsonObject {
                            put("post_id", moderation.postId)
                            put("moderator_id", moderation.moderatorId)
                            put("action", moderation.action)
                            put("reason", moderation.reason)
                        }
                    )

                val action = when (status) {
                    "approved" -> "approved"
                    "rejected" -> "rejected"
                    else -> "unapproved"
                }

                client
                    .from("alerts")
                    .insert(
                        buildJsonObject {
                            put("user_id", posts.value.first { it.post.postId == postId }.post.authorId)
                            put("type", "moderation_result")
                            put("message", "Your post has been $action by a moderator")
                            put("is_read", false)
                            put("created_at", Clock.System.now().toString())
                        }
                    )
            }
        } catch (e: Exception) {
            Log.e("PostRep", "Failed to update post status: $e")
        }
    }

    /**
     * Creates a new post with optional image, location, and tags.
     *
     * Inserts into `posts`, then sequentially inserts location, tags, and
     * uploads the image to Supabase storage.
     */
    suspend fun createPost(title: String, body: String, imageUri: Uri?, position: LatLng?, context: Context, tags: Set<Tag>) {
        try {
            val authorId = UserRep.currentUser.value?.userID ?: return
            val uid = UUID.randomUUID().toString()
            val now = Clock.System.now().toString()

            // ── 1. Insert the post row FIRST ──────────────────────────────
            client.from("posts").insert(
                PostInsert(
                    postID = uid,
                    authorID = authorId,
                    title = title,
                    content = body,
                    createdAt = now,
                    status = if (Tag.TEMPORARY in tags) "approved" else "awaiting approval",
                    hasLocation = position != null,
                )
            )

            // ── 2. Insert location (FK satisfied now post exists) ──────────
            if (position != null) {
                client.from("locations").insert(
                    LocationInsert(
                        postId = uid,
                        latitude = position.latitude,
                        longitude = position.longitude,
                    )
                )
            }

            // ── 3. Insert tags ─────────────────────────────────────────────
            if (tags.isNotEmpty()) {
                val tagNames = tags.map { it.dbName }

                val tagRows = client.from("tags")
                    .select {
                        filter { TagRow::name isIn tagNames }
                    }
                    .decodeList<TagRow>()

                val postTagInserts = tagRows.map { PostTagInsert(postId = uid, tagId = it.tagId) }

                if (postTagInserts.isNotEmpty()) {
                    client.from("post_tags").insert(postTagInserts)
                }
            }

            // ── 4. Upload image ────────────────────────────────────────────
            var imageUrl: String? = null
            if (imageUri != null) {
                val bytes = context.contentResolver.openInputStream(imageUri)?.readBytes()
                if (bytes != null) {
                    val path = "posts/$uid.jpg"
                    client.storage
                        .from("post_image")
                        .upload(path, bytes) {
                            upsert = false
                            contentType = ContentType.Image.JPEG
                        }
                    imageUrl = client.storage.from("post_image").publicUrl(path)
                }
            }

            // ── 5. Add to local state so it appears in My Posts immediately ──
            val status = if (Tag.TEMPORARY in tags) "approved" else "awaiting approval"
            val localPost = PostInfo(
                post = PostDetails(
                    postId = uid,
                    authorId = authorId,
                    title = title,
                    content = body,
                    createdAt = now,
                    expiresAt = null,
                    updatedAt = null,
                    hasLocation = position != null,
                    status = status
                ),
                likeCount = 0,
                commentCount = 0,
                tags = tags.filter { !it.isStatusTag }.map { PostTag(name = it.dbName) },
                images = if (imageUrl != null) listOf(PostImage(
                    url = imageUrl,
                    uploadedAt = Clock.System.now(),
                    caption = ""
                )) else emptyList(),
                location = position?.let { PostLocation(it.latitude, it.longitude) },
                username = Username(UserRep.currentUser.value?.username ?: "You")
            )
            posts.value = posts.value + localPost

        } catch (e: Exception) {
            Log.e("PostRep", "Failed to create post: $e")
        }
    }


    /**
     * Updates an existing post's title, body, location, tags, and image.
     *
     * Location and tags are replaced via delete-then-insert. Images use a
     * delete-then-upload pattern to work around storage RLS policies that
     * only allow INSERT (not upsert). After image changes, the post is
     * re-fetched to sync the updated image URL.
     */
    suspend fun updatePost(
        postId: String, title: String, body: String, position: LatLng?, tags: Set<Tag>,
        newImageUri: Uri? = null, removeImage: Boolean = false, context: Context? = null
    ) {
        try {
            client.from("posts").update({
                set("title", title)
                set("content", body)
                set("has_location", position != null)
            }) {
                filter { eq("post_id", postId) }
            }

            // Update location
            client.from("locations").delete {
                filter { eq("post_id", postId) }
            }
            if (position != null) {
                client.from("locations").insert(
                    LocationInsert(postId = postId, latitude = position.latitude, longitude = position.longitude)
                )
            }

            // Update tags: delete old, insert new
            client.from("post_tags").delete {
                filter { eq("post_id", postId) }
            }
            if (tags.isNotEmpty()) {
                val tagNames = tags.map { it.dbName }
                val tagRows = client.from("tags")
                    .select { filter { TagRow::name isIn tagNames } }
                    .decodeList<TagRow>()
                val postTagInserts = tagRows.map { PostTagInsert(postId = postId, tagId = it.tagId) }
                if (postTagInserts.isNotEmpty()) {
                    client.from("post_tags").insert(postTagInserts)
                }
            }

            // Handle image removal
            if (removeImage) {
                try {
                    client.from("post_images").delete {
                        filter { eq("post_id", postId) }
                    }
                    client.storage.from("post_image").delete("posts/$postId.jpg")
                } catch (e: Exception) {
                    Log.e("PostRep", "Failed to delete image: $e")
                }
            }

            // Handle new image upload
            if (newImageUri != null && context != null) {
                try { client.storage.from("post_image").delete("posts/$postId.jpg") } catch (_: Exception) {}
                val bytes = context.contentResolver.openInputStream(newImageUri)?.readBytes()
                if (bytes != null) {
                    client.storage.from("post_image").upload("posts/$postId.jpg", bytes) {
                        upsert = false
                        contentType = ContentType.Image.JPEG
                    }
                }
            }

            // Re-fetch post after image changes to get the updated image URL
            if (newImageUri != null || removeImage) {
                delay(500)
                val updated = fetchSinglePost(postId)
                if (updated != null) {
                    val list = posts.value.toMutableList()
                    val idx = list.indexOfFirst { it.post.postId == postId }
                    if (idx != -1) {
                        list[idx] = updated
                        posts.value = list
                    }
                }
            }

            Log.d("PostRep", "Post $postId updated successfully")
        } catch (e: Exception) {
            Log.e("PostRep", "Failed to update post: $e")
        }
    }

    /** Clears local post data and resets the channel flag. Called on logout. */
    fun reset() {
        posts.value = emptyList()
        channelInitialised = false
    }

    /**
     * Adds a comment to a post and creates a notification alert for the post author.
     */
    suspend fun addComment(postId: String, content: String) {
        val authorId = UserRep.currentUser.value?.userID ?: return
        val username = UserRep.currentUser.value?.username ?: "Someone"

        try {
            client.from("comments")
                .insert(CommentInsert(
                    postId = postId,
                    authorId = authorId,
                    content = content
                ))

            val now = Clock.System.now().toString()
            client.from("alerts").insert(
                buildJsonObject {
                    put("user_id", posts.value.first { it.post.postId == postId }.post.authorId)
                    put("type", "new_comment")
                    put("message", "$username commented on your post: \"$content\"")
                    put("is_read", false)
                    put("created_at", now)
                }
            )

        } catch (e: Exception) {
            Log.e("PostRep", "Failed to add comment: $e")
        }
    }

    /** Updates the content of an existing comment. */
    suspend fun updateComment(commentId: String, content: String) {
        try {
            client.from("comments").update({
                set("content", content)
            }) {
                filter { eq("comment_id", commentId) }
            }
        } catch (e: Exception) {
            Log.e("PostRep", "Failed to update comment: $e")
        }
    }
    /**
     * Toggles the like state for the current user on a post.
     *
     * Inserts or deletes a row in `post_likes` and creates a notification
     * alert for the post author when liking.
     */
    suspend fun toggleLike(postId: String, isLiked: Boolean) {
        val userId = UserRep.currentUser.value?.userID ?: return
        val username = UserRep.currentUser.value?.username ?: "Someone"

        try {
            if (isLiked) {
                val now = Clock.System.now().toString()

                client.from("post_likes").insert(
                    buildJsonObject {
                        put("post_id", postId)
                        put("user_id", userId)
                        put("created_at", now)
                    }
                )

                client.from("alerts").insert(
                    buildJsonObject {
                        put("user_id", posts.value.first { it.post.postId == postId }.post.authorId)
                        put("type", "new_like")
                        put("message", "$username liked your post!")
                        put("is_read", false)
                        put("created_at", now)
                    }
                )

            } else {
                client.from("post_likes").delete {
                    filter {
                        eq("post_id", postId)
                        eq("user_id", userId)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("PostRep", "Failed to update like status: $e")
        }
    }

}


/** DTO for inserting a new comment into the `comments` table. */
@Serializable
data class CommentInsert(
    @SerialName("post_id") val postId: String,
    @SerialName("author_id") val authorId: String,
    val content: String
)