package com.funkick.app.core.data

import com.funkick.app.core.model.*
import com.funkick.app.core.model.Category.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** Demo content. All dates are relative to [now] so the app always has an upcoming weekend. */
object SeedData {
    const val ME = "me"

    val venues = listOf(
        Venue("Marina Beach Lighthouse", "Mylapore", 0.82f, 0.46f, 6.2),
        Venue("Elliot's Beach", "Besant Nagar", 0.78f, 0.66f, 2.4),
        Venue("Mahabalipuram Shore Temple", "ECR", 0.80f, 0.94f, 55.0),
        Venue("Amethyst Cafe", "Royapettah", 0.60f, 0.42f, 5.8),
        Venue("VR Chennai", "Anna Nagar", 0.28f, 0.30f, 12.0),
        Venue("Phoenix Marketcity", "Velachery", 0.46f, 0.72f, 4.1),
        Venue("Turf Town Arena", "Velachery", 0.40f, 0.76f, 4.8),
        Venue("Tower Park", "Anna Nagar", 0.22f, 0.24f, 13.1),
        Venue("The Music Academy", "Royapettah", 0.64f, 0.46f, 5.5),
        Venue("DakshinaChitra", "Muttukadu", 0.76f, 0.86f, 28.0),
        Venue("Muttukadu Boat House", "ECR", 0.82f, 0.83f, 30.0),
        Venue("Pulicat Lake Jetty", "Pulicat", 0.66f, 0.06f, 62.0),
        Venue("Semmozhi Poonga", "Teynampet", 0.54f, 0.48f, 5.0),
        Venue("Government Museum", "Egmore", 0.62f, 0.32f, 9.0),
        Venue("Kapaleeshwarar Temple Tank", "Mylapore", 0.70f, 0.52f, 4.6),
        Venue("Guindy National Park Gate", "Guindy", 0.42f, 0.60f, 3.9),
        Venue("Pondicherry Promenade", "Pondicherry", 0.58f, 0.97f, 150.0),
    )

    private fun venue(name: String) = venues.first { it.name.startsWith(name) }

    private fun person(
        id: String, name: String, age: Int, gender: Gender, area: String, bio: String, interests: String,
        verified: Boolean, rating: Double, attended: Int, noShows: Int, hosted: Int, today: LocalDate,
    ) = User(
        id, name, today.minusYears(age.toLong()).minusMonths(2), gender, area, bio,
        interests.split(","), verified, rating, attended, noShows, hosted,
    )

    fun users(today: LocalDate): List<User> {
        val w = Gender.WOMAN
        val m = Gender.MAN
        return listOf(
            person(ME, "Arjun Kumar", 26, m, "Adyar", "Backend dev. Weekends are for beaches and filter coffee.", "Trips,Cafes,Football", true, 4.8, 9, 0, 2, today),
            person("u1", "Priya Raman", 27, w, "Besant Nagar", "Product designer who plans sunrise walks and actually shows up.", "Cafes,Photography,Trips", true, 4.9, 31, 1, 14, today),
            person("u2", "Karthik Subramanian", 29, m, "Velachery", "Turf football every Saturday. Beginners welcome.", "Football,Cricket,Running", true, 4.8, 44, 2, 22, today),
            person("u3", "Divya Lakshmi", 24, w, "Mylapore", "Carnatic music, temple architecture and long walks.", "Music,Heritage,Books", true, 4.9, 18, 0, 6, today),
            person("u4", "Mohammed Faizal", 31, m, "Anna Nagar", "Road trips down ECR. I drive, you DJ.", "Road trips,Food,Movies", true, 4.7, 27, 2, 11, today),
            person("u5", "Sneha Iyer", 23, w, "Adyar", "Final-year student. New to Chennai and exploring.", "Cafes,Art,Movies", false, 4.6, 5, 0, 1, today),
            person("u6", "Rahul Menon", 28, m, "Thiruvanmiyur", "Kayaking, cycling and anything near water.", "Kayaking,Cycling,Trips", true, 4.8, 20, 1, 8, today),
            person("u7", "Ananya Krishnan", 26, w, "Nungambakkam", "Film society regular. Post-movie debates included.", "Movies,Theatre,Food", true, 4.7, 16, 1, 5, today),
            person("u8", "Vignesh Raj", 25, m, "Porur", "Birder. Early mornings, long lenses.", "Birding,Photography,Nature", true, 4.9, 12, 0, 4, today),
            person("u9", "Meera Nair", 30, w, "OMR", "Moved from Kochi. Collecting good weekends.", "Heritage,Trips,Cooking", true, 4.8, 14, 1, 3, today),
            person("u10", "Aditya Sharma", 24, m, "Guindy", "Chess, cricket, chai.", "Cricket,Chess,Cafes", false, 4.4, 7, 2, 0, today),
            person("u11", "Lavanya Sundar", 28, w, "T Nagar", "Dancer and weekend food hunter.", "Dance,Food,Music", true, 4.7, 21, 1, 7, today),
            person("u12", "Naveen Prakash", 33, m, "Tambaram", "Trek lead on long weekends.", "Trekking,Running,Trips", true, 4.8, 36, 1, 15, today),
            person("u13", "Fathima Zahra", 25, w, "Egmore", "Museum hopper and sketcher.", "Art,Heritage,Cafes", true, 4.9, 10, 0, 2, today),
            person("u14", "Sanjay Venkat", 22, m, "Ambattur", "Badminton and board games.", "Badminton,Games,Movies", false, 4.5, 4, 1, 0, today),
            person("u15", "Keerthana Mohan", 27, w, "Anna Nagar", "Yoga on Sundays, biryani right after.", "Yoga,Food,Trips", true, 4.8, 15, 0, 4, today),
        )
    }

    private val defaultRules = listOf("Meet at the public meeting point", "Split costs fairly", "Tell the host if you can't make it")

    fun data(now: LocalDateTime): AppData {
        val today = now.toLocalDate()
        val sat = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
            .let { if (today.dayOfWeek == DayOfWeek.SUNDAY) today.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)) else it }
        val sun = sat.plusDays(1)
        fun at(date: LocalDate, hour: Int, minute: Int = 0): LocalDateTime {
            val t = date.atTime(LocalTime.of(hour, minute))
            // Anything "this weekend" that has already started rolls to next week.
            return if (t.isAfter(now.plusHours(2))) t else t.plusWeeks(1)
        }
        fun ids(vararg n: Int) = n.map { "u$it" }
        fun plan(
            id: String, title: String, cat: Category, venueName: String, meet: String, start: LocalDateTime, hours: Int,
            members: List<String>, capacity: Int, mode: JoinMode, desc: String, cost: Int = 0, womenOnly: Boolean = false,
            status: PlanStatus = PlanStatus.PUBLISHED, waitlist: List<String> = emptyList(),
        ) = Plan(
            id, title, cat, desc, venue(venueName), meet, start, hours, members.first(), capacity, mode, womenOnly,
            cost, defaultRules, status, members, waitlist,
        )

        val o = JoinMode.OPEN
        val a = JoinMode.APPROVAL
        val plans = listOf(
            plan("s1", "Sunrise walk on the Marina", EXPLORE, "Marina", "Lighthouse ticket counter", at(sat, 6), 2, ids(1, 3, 9, 13), 10, o,
                "An easy 4 km walk from the lighthouse as the city wakes up, ending with sundal and filter coffee. Come as you are."),
            plan("s2", "5-a-side turf football", SPORTS, "Turf Town", "Reception desk", at(sat, 17), 2, ids(2, 10, 14, 6, 12, 8, 4, 1, 15), 10, o,
                "Friendly five-a-side, mixed levels. Bibs and balls are sorted. Bring studs or trainers and water.", cost = 200),
            plan("s3", "Cafe crawl in Royapettah", CAFE, "Amethyst", "Amethyst garden gate", at(sat, 11), 3, ids(5, 7, 13), 6, a,
                "Three cafes, one table at each. We compare cold coffees very seriously. Good for people new to the city.", cost = 500),
            plan("s4", "ECR drive to Mahabalipuram", TRIPS, "Mahabalipuram", "Thiruvanmiyur bus depot entrance", at(sun, 6, 30), 10, ids(4, 1, 6, 9, 12, 15), 8, a,
                "Shore Temple in the morning light, seafood lunch and back by evening. Two cars, fuel split equally.", cost = 900),
            plan("s5", "December season concert", EVENTS, "The Music Academy", "Main gate, under the banner", at(sun, 16), 3, ids(3, 11, 9), 8, o,
                "An evening kutcheri followed by canteen tiffin. First-timers to Carnatic music are very welcome.", cost = 300),
            plan("s6", "Movie night and debrief", MOVIES, "VR Chennai", "Food court, near the escalator", at(sat, 19), 4, ids(7, 5, 14, 4, 10, 2), 6, o,
                "Catching the new Tamil release, then thirty minutes of strong opinions over dessert.", cost = 350, waitlist = ids(11)),
            plan("s7", "Kayaking at Muttukadu", TRIPS, "Muttukadu", "Boat house ticket window", at(sun, 7), 3, ids(6, 8, 12), 8, o,
                "Calm backwater paddling with life jackets provided. No experience needed, a change of clothes is.", cost = 650),
            plan("s8", "Besant Nagar sketch meet", CAFE, "Elliot", "Schmidt memorial", at(sun, 17), 2, ids(13, 1, 5), 8, o,
                "Sketch the beach, swap pages, grab bajji. Pencils optional, curiosity not."),
            plan("s9", "Women's sunday yoga and brunch", SPORTS, "Semmozhi", "Ticket counter", at(sun, 8), 3, ids(15, 3, 11), 8, o,
                "Gentle flow on the lawn followed by brunch nearby. Carry your own mat.", cost = 250, womenOnly = true),
            plan("s10", "Pulicat flamingo spotting", EXPLORE, "Pulicat", "Central station, gate 3", at(sun.plusWeeks(1), 5), 9, ids(8, 12, 9), 7, a,
                "Peak season for flamingos. Boat ride, packed breakfast and a proper birding primer.", cost = 1100),
            plan("s11", "DakshinaChitra heritage day", EXPLORE, "DakshinaChitra", "Entrance ticket counter", at(sat.plusWeeks(1), 10), 5, ids(9, 3, 13, 15), 10, o,
                "Heritage houses, pottery and a long South Indian lunch. Carpool from Thiruvanmiyur.", cost = 400),
            plan("s12", "Pondy weekend escape", TRIPS, "Pondicherry", "CMBT platform 5", at(sat.plusWeeks(1), 6), 36, ids(12, 4, 1, 15, 6), 10, a,
                "Two days: promenade sunrise, French quarter cycling and a hostel stay. Separate dorms.", cost = 2800),
            plan("s13", "Sunday box cricket", SPORTS, "Tower Park", "North gate", at(sun, 6, 30), 3, ids(10, 2, 14), 12, o,
                "Tennis-ball cricket, short overs, everyone bats. Loser team buys tea."),
            plan("s14", "Museum morning in Egmore", EXPLORE, "Government Museum", "Bronze gallery steps", at(sat, 10), 3, ids(13, 9), 6, a,
                "Chola bronzes with someone who can actually explain them. Entry ticket only.", cost = 50),
            // Hosted by the signed-in user, with requests waiting.
            plan("s15", "Filter coffee and board games", CAFE, "Kapaleeshwarar", "East tank steps", at(sat, 16), 3, listOf(ME, "u5", "u14"), 6, a,
                "Classic filter coffee, then Catan and Uno at a cafe two streets away. Newcomers always get the first turn.", cost = 250),
            // Joined by the signed-in user.
            plan("s16", "Guindy nature trail", EXPLORE, "Guindy National", "Main gate", at(sun, 9), 3, listOf("u8", ME, "u1", "u10"), 8, o,
                "A slow walk with deer, blackbuck and a lot of quiet. Wear covered shoes."),
            // Starts soon, so check-in can be tried immediately.
            plan("s17", "Evening chai at Elliot's", CAFE, "Elliot", "Schmidt memorial", now.plusMinutes(40).withSecond(0).withNano(0), 2, listOf("u1", ME, "u3", "u5"), 8, o,
                "Chai, sea breeze and easy conversation. Look for the orange tote bag."),
            // Past plans.
            plan("x1", "Night cycling on ECR", SPORTS, "Muttukadu", "Akkarai signal", now.minusDays(8).withHour(5), 3, listOf("u6", ME, "u2", "u12"), 8, o,
                "30 km at an easy pace with breakfast at the end.", status = PlanStatus.COMPLETED),
            plan("x2", "Phoenix film night", MOVIES, "Phoenix", "Box office", now.minusDays(15).withHour(18), 4, listOf(ME, "u7", "u10"), 6, o,
                "Late evening show and dinner after.", status = PlanStatus.COMPLETED),
            plan("x3", "Mylapore food walk", EXPLORE, "Kapaleeshwarar", "West gopuram", now.minusDays(22).withHour(17), 3, listOf("u11", ME, "u3", "u9"), 8, a,
                "Six stops, shared plates.", status = PlanStatus.COMPLETED),
        )

        val requests = listOf(
            JoinRequest("q1", "s15", "u13", "I have Ticket to Ride, can I bring it?", now.minusHours(3)),
            JoinRequest("q2", "s15", "u10", "In for Catan. I play to win.", now.minusHours(7)),
            JoinRequest("q3", "s15", "u9", "New to board games, still keen.", now.minusHours(20)),
        )

        var n = 0
        fun msg(plan: String, from: String?, text: String, minsAgo: Long) =
            Message("seed${n++}", plan, from, text, now.minusMinutes(minsAgo))
        val messages = listOf(
            msg("s17", null, "Priya kicked off this plan", 1500),
            msg("s17", "u1", "Meeting at the Schmidt memorial. I'll carry an orange tote.", 190),
            msg("s17", "u3", "Perfect. Coming straight from Mylapore.", 160),
            msg("s17", "u5", "First plan for me in Chennai, excited!", 45),
            msg("s1", "u1", "Sunrise is at 6:20. Meet by the ticket counter!", 130),
            msg("s1", "u3", "I know the best sundal cart. Trust me.", 70),
            msg("s16", "u8", "Gate opens at 9. Carry ID, they check at the entrance.", 600),
            msg("s16", "u10", "Noted. Bringing water for two.", 420),
            msg("s15", null, "Arjun kicked off this plan", 3000),
            msg("s15", "u5", "Can we do the cafe with the outdoor tables?", 300),
            msg("s15", "u14", "+1, more room for the board", 280),
            msg("x1", "u6", "Great ride everyone. Same time next month?", 11000),
        )

        val reviews = listOf(
            Review("v1", "x2", "u7", ME, 5, listOf("Punctual", "Great host"), "Booked everything ahead and kept the group together.", true, now.minusDays(14)),
            Review("v2", "x1", "u6", ME, 5, listOf("Friendly"), "Easy company and kept pace with the slowest rider.", true, now.minusDays(7)),
            Review("v3", "x3", "u11", "u3", 5, listOf("Friendly", "Punctual"), "Knows every stall in Mylapore.", true, now.minusDays(21)),
            Review("v4", "x1", ME, "u2", 5, listOf("Great energy"), "Set a comfortable pace.", true, now.minusDays(7)),
        )

        val notices = listOf(
            Notice("seedn1", NoticeType.REQUEST, "3 people want to join", "Filter coffee and board games", "s15", now.minusHours(3)),
            Notice("seedn2", NoticeType.REMINDER, "Starting soon", "Evening chai at Elliot's begins shortly. Check in when you arrive.", "s17", now.minusMinutes(20)),
            Notice("seedn3", NoticeType.REVIEW, "How was the ride?", "Rate your crew from Night cycling on ECR.", "x1", now.minusDays(7), read = true),
        )

        return AppData(
            meId = ME,
            users = users(today).associateBy { it.id },
            plans = plans,
            requests = requests,
            messages = messages,
            reviews = reviews,
            notices = notices,
            savedIds = setOf("s7"),
            lastReadAt = mapOf("s16" to now, "s15" to now.minusHours(6), "s17" to now.minusHours(2), "x1" to now),
        )
    }
}
