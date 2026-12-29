package com.example.world

import com.example.model.*

/**
 * Businesses, Store Inventory, Jobs, and 54 structured open-world missions.
 */
object GameplayCatalog {
    val businesses: List<BusinessDef> = listOf(
        BusinessDef("biz_tea", "Rahim's Cha Dokan", "Tea Stall", 1800, 260, 70, 68f, -16f, "Popular riverside tea stall serving ginger cha and snacks."),
        BusinessDef("biz_grocery", "Bazaar Grocery", "Local Shop", 3200, 440, 130, 68f, 18f, "Neighborhood shop selling rice, spices, and household essentials."),
        BusinessDef("biz_diner", "Padma Diner", "Restaurant", 6500, 820, 260, 8f, 20f, "Bustling city restaurant famous for biryani and river fish."),
        BusinessDef("biz_garage", "Central Auto Garage", "Service", 9000, 1080, 340, -52f, -64f, "Full-service tuning, fuel, and repair center in City Heights."),
        BusinessDef("biz_super", "Green Supermarket", "Supermarket", 14000, 1650, 520, -76f, -64f, "High-traffic modern supermarket near Residential Avenue."),
        BusinessDef("biz_hotel", "Grand Padma Hotel", "Property", 28000, 3100, 950, 8f, -20f, "Luxury waterfront hotel overlooking the river and bridges."),
    )

    val shopItems: List<ShopItem> = listOf(
        ShopItem("water", "Mineral Water", 25, "Drink", thirstGain = 38f, energyGain = 6f, description = "Refreshing cold water bottle."),
        ShopItem("cha", "Hot Ginger Cha", 30, "Drink", thirstGain = 22f, energyGain = 24f, description = "Classic Bangladesh village tea."),
        ShopItem("biryani", "Padma Biryani", 85, "Food", hungerGain = 52f, energyGain = 18f, healthGain = 10f, description = "Rich spiced rice and tender meat."),
        ShopItem("fish_meal", "Grilled Hilsa", 120, "Food", hungerGain = 62f, energyGain = 22f, healthGain = 15f, description = "Signature river fish dinner."),
        ShopItem("energy_drink", "Volt Energy", 65, "Drink", thirstGain = 20f, energyGain = 48f, description = "Instant stamina recharge."),
        ShopItem("first_aid", "First Aid Kit", 150, "Health", healthGain = 65f, description = "Restores health in emergencies."),
        ShopItem("fuel_can", "Fuel Canister", 110, "Auto", fuelGain = 55f, description = "Refuels your active vehicle anywhere."),
        ShopItem("repair_kit", "Repair Toolkit", 180, "Auto", description = "Fixes vehicle body & engine condition."),
        ShopItem("fertilizer", "Paddy Fertilizer", 95, "Farm", description = "Boosts village farming bonus payouts."),
        ShopItem("fishing_rod", "Bamboo Rod", 220, "Sport", description = "Improves river fishing rewards."),
        ShopItem("football", "Match Football", 140, "Sport", description = "Boosts park football mini-game prize."),
        ShopItem("cricket_bat", "Willow Bat", 260, "Sport", description = "Boosts village cricket score bonus."),
    )

    val vehicleColors: List<Int> = listOf(
        0xFFEF4444.toInt(), // Crimson
        0xFF3B82F6.toInt(), // Cobalt
        0xFF10B981.toInt(), // Emerald
        0xFFF59E0B.toInt(), // Amber
        0xFFF8FAFC.toInt(), // Pearl White
        0xFF1E293B.toInt(), // Midnight Slate
        0xFFA855F7.toInt(), // Violet
        0xFF06B6D4.toInt(), // River Cyan
    )

    // 54 handcrafted open-world missions covering all 8 categories
    val missions: List<MissionDef> = buildList {
        var id = 1
        fun m(title: String, cat: MissionCategory, desc: String, target: String, x: Float, z: Float, cash: Int, xp: Int) {
            add(MissionDef(id++, title, cat, desc, target, x, z, cash, xp))
        }

        // Exploration (7)
        m("Welcome to Downtown", MissionCategory.EXPLORATION, "Walk or drive to Apex Sky Tower plaza.", "Apex Sky Tower", -28f, -50f, 250, 40)
        m("Cross the North Bridge", MissionCategory.EXPLORATION, "Drive east across the North Bridge into Shonar Village.", "North Bridge East", 60f, -40f, 350, 60)
        m("Visit Shonar Mosque", MissionCategory.EXPLORATION, "Pay a peaceful visit to the white-domed Village Mosque.", "Shonar Mosque", 74f, -49f, 300, 50)
        m("Padma Fishing Ghat", MissionCategory.EXPLORATION, "Head down to the river pier in the village.", "Fishing Ghat", 58f, 0f, 300, 55)
        m("Airport Sightseeing", MissionCategory.EXPLORATION, "Explore Sohan International Airport in the southwest.", "Sohan Airport", -126f, 102f, 450, 75)
        m("Metro Rail Discovery", MissionCategory.EXPLORATION, "Check out the bustling Metro Rail Station.", "Metro Rail Station", -28f, 96f, 380, 65)
        m("Cross the South Bridge", MissionCategory.EXPLORATION, "Loop back across the South Bridge toward Police HQ.", "South Bridge", 40f, 40f, 350, 60)

        // Delivery (7)
        m("Cha Stall Express", MissionCategory.DELIVERY, "Deliver tea supplies from City Mall to Rahim's Cha Dokan.", "Cha Dokan", 68f, -10f, 420, 70)
        m("Hospital Medicine Run", MissionCategory.DELIVERY, "Bring urgent medical crates to City Hospital.", "City Hospital", -28f, 32f, 520, 85)
        m("Bank Document Drop", MissionCategory.DELIVERY, "Deliver sealed envelopes to National Bank.", "National Bank", -2f, -62f, 460, 75)
        m("School Books Parcel", MissionCategory.DELIVERY, "Bring new textbooks to Village Primary School.", "Village School", 68f, 52f, 440, 75)
        m("Fresh Hilsa Supply", MissionCategory.DELIVERY, "Deliver chilled river fish to Padma Diner.", "Padma Diner", -2f, 20f, 480, 80)
        m("College Lab Gear", MissionCategory.DELIVERY, "Drop laboratory kits at City College.", "City College", -108f, -62f, 500, 85)
        m("Airport Cargo Courier", MissionCategory.DELIVERY, "Rush express cargo to Airport Terminal.", "Airport Terminal", -126f, 100f, 650, 110)

        // Driving (7)
        m("Downtown Cruise", MissionCategory.DRIVING, "Drive smoothly past Sohan Center Plaza.", "Sohan Center", -28f, -8f, 350, 60)
        m("Highway Bridge Sprint", MissionCategory.DRIVING, "Cross from City Waterfront to Village Bazaar.", "Village Bazaar", 76f, 0f, 480, 85)
        m("Garage Tune-Up Visit", MissionCategory.DRIVING, "Pull into Central Auto Garage for an inspection.", "Central Garage", -52f, -52f, 380, 65)
        m("Bus Terminal Loop", MissionCategory.DRIVING, "Reach Central Bus Terminal safely.", "Bus Terminal", -108f, 62f, 420, 70)
        m("Skyline Night Drive", MissionCategory.DRIVING, "Cruise north to Emerald Tower.", "Emerald Tower", -76f, -94f, 500, 85)
        m("Riverside Grand Tour", MissionCategory.DRIVING, "Drive along the riverfront to Riverview Heights.", "Riverview Heights", 8f, -92f, 520, 90)
        m("Farmland Rally", MissionCategory.DRIVING, "Navigate rural lanes out to Harvest Barn.", "Harvest Barn", 122f, -82f, 580, 100)

        // Farming (7)
        m("Morning Paddy Check", MissionCategory.FARMING, "Inspect the lush western rice field.", "Rice Field West", 102f, -18f, 320, 55)
        m("Eastern Terrace Care", MissionCategory.FARMING, "Check irrigation channels in the east paddies.", "Rice Field East", 140f, -18f, 380, 65)
        m("South Field Planting", MissionCategory.FARMING, "Walk through the southern rice plot.", "South Paddy", 102f, 18f, 360, 60)
        m("Barn Grain Storage", MissionCategory.FARMING, "Bring grain yield report to Golden Harvest Barn.", "Harvest Barn", 122f, -82f, 450, 80)
        m("Northern Paddy Survey", MissionCategory.FARMING, "Inspect the northern emerald plots.", "North Paddy", 102f, -62f, 400, 70)
        m("Bazaar Harvest Sale", MissionCategory.FARMING, "Deliver village rice sacks to Bazaar Grocery.", "Bazaar Grocery", 68f, 12f, 480, 85)
        m("East Cottage Support", MissionCategory.FARMING, "Check supplies at East Paddy Cottage.", "East Cottage", 140f, -82f, 420, 75)

        // Business (7)
        m("Meet Rahim the Owner", MissionCategory.BUSINESS, "Visit Rahim's Cha Dokan to scout your first stall.", "Cha Dokan", 68f, -10f, 400, 70)
        m("Bazaar Market Survey", MissionCategory.BUSINESS, "Review foot traffic at Fish & Spice Stall.", "Spice Stall", 82f, 12f, 450, 75)
        m("Diner Expansion Scout", MissionCategory.BUSINESS, "Check kitchen demand at Padma Diner.", "Padma Diner", -2f, 20f, 550, 95)
        m("Supermarket Logistics", MissionCategory.BUSINESS, "Audit inventory at Green Supermarket.", "Supermarket", -76f, -52f, 600, 100)
        m("Auto Service Partnership", MissionCategory.BUSINESS, "Visit Central Garage for fleet maintenance.", "Central Garage", -52f, -52f, 620, 105)
        m("Bank Investment Meeting", MissionCategory.BUSINESS, "Speak with bankers at National Bank.", "National Bank", -2f, -62f, 700, 120)
        m("Hotel Franchise Deal", MissionCategory.BUSINESS, "Tour Grand Padma Hotel lobby for ownership.", "Grand Hotel", -2f, -20f, 950, 160)

        // Shopping (6)
        m("First Grocery Run", MissionCategory.SHOPPING, "Visit Green Supermarket in City Heights.", "Supermarket", -76f, -52f, 300, 50)
        m("Metro Mall Fashion Stop", MissionCategory.SHOPPING, "Head to Metro Shopping Mall entrance.", "Metro Mall", -58f, 20f, 380, 65)
        m("Bazaar Spice Hunt", MissionCategory.SHOPPING, "Browse fresh produce at Village Bazaar.", "Village Bazaar", 74f, 12f, 340, 60)
        m("Evening Tea Break", MissionCategory.SHOPPING, "Grab a warm cup at Rahim's Cha Dokan.", "Cha Dokan", 68f, -10f, 280, 50)
        m("Dinner at Padma Diner", MissionCategory.SHOPPING, "Pick up a hearty meal at Padma Diner.", "Padma Diner", -2f, 20f, 360, 65)
        m("Auto Parts Restock", MissionCategory.SHOPPING, "Pick up spare parts near Central Garage.", "Central Garage", -52f, -52f, 440, 75)

        // Rescue & Community (7)
        m("Riverfront Safety Check", MissionCategory.RESCUE, "Check safety buoys at Padma Fishing Ghat.", "Fishing Ghat", 58f, 0f, 420, 75)
        m("Fire Station Standby", MissionCategory.RESCUE, "Report to Fire Station for equipment check.", "Fire Station", -62f, 64f, 480, 85)
        m("Hospital Supply Assist", MissionCategory.RESCUE, "Support Dr. Ayesha at City Hospital entrance.", "City Hospital", -28f, 32f, 520, 90)
        m("Police Traffic Check", MissionCategory.RESCUE, "Check in with Officer Kamal at Police HQ.", "Police Station", -2f, 64f, 460, 80)
        m("School Safety Walk", MissionCategory.RESCUE, "Ensure crosswalk clarity at Village School.", "Village School", 68f, 52f, 410, 70)
        m("Storm Drainage Check", MissionCategory.RESCUE, "Inspect riverbank embankment east of Downtown.", "Waterfront", 20f, 0f, 450, 80)
        m("Airport Emergency Drill", MissionCategory.RESCUE, "Complete safe runway inspection at Airport.", "Airport Runway", -126f, 108f, 680, 120)

        // Sports & Adventure (6)
        m("Park Football Warmup", MissionCategory.SPORTS, "Head to Central Park football pitch.", "Football Pitch", -76f, -20f, 360, 65)
        m("Village Cricket Pitch", MissionCategory.SPORTS, "Meet Shakib at the Shonar Village cricket ground.", "Cricket Pitch", 100f, 58f, 420, 75)
        m("Padma Angling Challenge", MissionCategory.SPORTS, "Visit the Fishing Ghat to catch river fish.", "Fishing Ghat", 58f, 0f, 400, 70)
        m("Gym Power Session", MissionCategory.SPORTS, "Train stamina at Iron Fitness Gym.", "Fitness Gym", -30f, 52f, 380, 65)
        m("North Bridge Time Trial", MissionCategory.SPORTS, "Sprint across the North Bridge to the village gate.", "North Bridge", 40f, -40f, 550, 95)
        m("Grand Open-World Tour", MissionCategory.SPORTS, "Celebrate mastery by returning to Sohan City Villa.", "City Villa", -112f, 20f, 1200, 220)
    }
}
