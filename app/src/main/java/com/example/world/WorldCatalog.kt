package com.example.world

import com.example.model.*

/**
 * Handcrafted open-world geography connecting a modern City (West) and a
 * Bangladesh Village (East) across the Padma Channel river via two bridges.
 */
object WorldCatalog {
    const val WORLD_HALF_X = 165f
    const val WORLD_HALF_Z = 152f

    // River north-south channel
    const val RIVER_MIN_X = 26f
    const val RIVER_MAX_X = 54f
    const val WATER_LEVEL_Y = -0.35f

    // Two wide bridges across the river
    const val BRIDGE_NORTH_Z_MIN = -46.5f
    const val BRIDGE_NORTH_Z_MAX = -33.5f
    const val BRIDGE_SOUTH_Z_MIN = 33.5f
    const val BRIDGE_SOUTH_Z_MAX = 46.5f

    // Rice field plots in the East village
    data class FieldRect(val xMin: Float, val xMax: Float, val zMin: Float, val zMax: Float, val color: Int)

    val riceFields: List<FieldRect> = listOf(
        FieldRect(92f, 114f, -30f, -6f, 0xFF4D9A2F.toInt()),
        FieldRect(92f, 114f, 6f, 28f, 0xFF5FA832.toInt()),
        FieldRect(128f, 152f, -30f, -6f, 0xFF448B29.toInt()),
        FieldRect(128f, 152f, 6f, 28f, 0xFF66B337.toInt()),
        FieldRect(92f, 114f, -74f, -50f, 0xFF57A130.toInt()),
        FieldRect(128f, 152f, -74f, -50f, 0xFF4E942A.toInt()),
    )

    // Football pitch in Central Park (West) & Cricket field in Village (East)
    val footballPitch = FieldRect(-90f, -62f, -30f, -10f, 0xFF2D8A43.toInt())
    val cricketField = FieldRect(86f, 114f, 50f, 76f, 0xFF3E9440.toInt())

    // Airport runway in SW corner
    val airportRunway = FieldRect(-156f, -110f, 102f, 118f, 0xFF30363D.toInt())

    fun isInRiverWater(x: Float, z: Float): Boolean {
        if (x < RIVER_MIN_X || x > RIVER_MAX_X) return false
        val onNorthBridge = z in BRIDGE_NORTH_Z_MIN..BRIDGE_NORTH_Z_MAX
        val onSouthBridge = z in BRIDGE_SOUTH_Z_MIN..BRIDGE_SOUTH_Z_MAX
        return !onNorthBridge && !onSouthBridge
    }

    fun isOnBridge(x: Float, z: Float): Boolean {
        if (x < RIVER_MIN_X - 2f || x > RIVER_MAX_X + 2f) return false
        return z in BRIDGE_NORTH_Z_MIN..BRIDGE_NORTH_Z_MAX || z in BRIDGE_SOUTH_Z_MIN..BRIDGE_SOUTH_Z_MAX
    }

    fun groundHeightAt(x: Float, z: Float): Float {
        if (isOnBridge(x, z)) return 0.55f
        if (isInRiverWater(x, z)) return WATER_LEVEL_Y - 0.15f
        return 0f
    }

    fun districtAt(x: Float, z: Float): District {
        return when {
            x in (RIVER_MIN_X - 18f)..(RIVER_MAX_X + 10f) -> District.RIVERSIDE
            x < -102f && z > 66f -> District.AIRPORT_TRANSIT
            x < -44f && z in -36f..36f -> District.COMMERCIAL
            x < 26f && z < -46f -> District.RESIDENTIAL
            x < 26f -> District.DOWNTOWN
            x in 54f..90f && z in -28f..32f -> District.MARKET
            x > 88f && z < 44f -> District.FARMLAND
            else -> District.VILLAGE
        }
    }

    // All city + village buildings carefully laid out between avenues
    val buildings: List<WorldBuilding> = listOf(
        // === DOWNTOWN CITY (West of river) ===
        WorldBuilding("b_apex_tower", "Apex Sky Tower", BuildingType.SKYSCRAPER, -28f, -62f, 16f, 16f, 44f, 0xFF334E68.toInt(), 0xFF7DD3FC.toInt(), 0xFF1E293B.toInt(), District.DOWNTOWN, 0f, 10f),
        WorldBuilding("b_sohan_tower", "Sohan Center", BuildingType.SKYSCRAPER, -28f, -18f, 14f, 14f, 36f, 0xFF2B4157.toInt(), 0xFF38BDF8.toInt(), 0xFF0F172A.toInt(), District.DOWNTOWN, 0f, 9f),
        WorldBuilding("b_hotel", "Grand Padma Hotel", BuildingType.HOTEL, 8f, -20f, 15f, 14f, 26f, 0xFFD6C7B2.toInt(), 0xFF60A5FA.toInt(), 0xFF475569.toInt(), District.DOWNTOWN, -9f, 0f),
        WorldBuilding("b_bank", "National Bank", BuildingType.BANK, 8f, -62f, 14f, 12f, 16f, 0xFFE2E8F0.toInt(), 0xFF0EA5E9.toInt(), 0xFF334155.toInt(), District.DOWNTOWN, -9f, 0f),
        WorldBuilding("b_restaurant", "Padma Diner", BuildingType.RESTAURANT, 8f, 20f, 13f, 12f, 7.5f, 0xFFD97706.toInt(), 0xFFFEF3C7.toInt(), 0xFF78350F.toInt(), District.DOWNTOWN, -8f, 0f),
        WorldBuilding("b_hospital", "City Hospital", BuildingType.HOSPITAL, -28f, 20f, 18f, 14f, 15f, 0xFFF1F5F9.toInt(), 0xFFEF4444.toInt(), 0xFF94A3B8.toInt(), District.DOWNTOWN, 0f, 9f),
        WorldBuilding("b_gym", "Iron Fitness Gym", BuildingType.GYM, -28f, 64f, 14f, 12f, 8.5f, 0xFF1E293B.toInt(), 0xFF22C55E.toInt(), 0xFF0F172A.toInt(), District.DOWNTOWN, 0f, -8f),
        WorldBuilding("b_police", "City Police Station", BuildingType.POLICE_STATION, 8f, 64f, 14f, 12f, 10f, 0xFF1D4ED8.toInt(), 0xFFE2E8F0.toInt(), 0xFF1E3A8A.toInt(), District.DOWNTOWN, -9f, 0f),

        // === COMMERCIAL & RESIDENTIAL ===
        WorldBuilding("b_mall", "Metro Shopping Mall", BuildingType.MALL, -76f, 20f, 24f, 18f, 14f, 0xFF64748B.toInt(), 0xFFF59E0B.toInt(), 0xFF334155.toInt(), District.COMMERCIAL, 14f, 0f),
        WorldBuilding("b_garage", "Central Auto Garage", BuildingType.GARAGE, -52f, -64f, 14f, 12f, 7f, 0xFF475569.toInt(), 0xFFF97316.toInt(), 0xFF1E293B.toInt(), District.RESIDENTIAL, 0f, 8f),
        WorldBuilding("b_supermarket", "Green Supermarket", BuildingType.SUPERMARKET, -76f, -64f, 18f, 13f, 8.5f, 0xFF15803D.toInt(), 0xFFDCFCE7.toInt(), 0xFF14532D.toInt(), District.RESIDENTIAL, 0f, 8f),
        WorldBuilding("b_school", "City College", BuildingType.SCHOOL, -124f, -62f, 22f, 15f, 12f, 0xFFB45309.toInt(), 0xFFFEF3C7.toInt(), 0xFF78350F.toInt(), District.RESIDENTIAL, 13f, 0f),
        WorldBuilding("b_apt_1", "Skyline Apartments", BuildingType.APARTMENT, -124f, -20f, 16f, 14f, 28f, 0xFFCBD5E1.toInt(), 0xFF38BDF8.toInt(), 0xFF475569.toInt(), District.RESIDENTIAL, 10f, 0f),
        WorldBuilding("b_home_city", "Sohan City Villa", BuildingType.HOUSE, -124f, 20f, 12f, 11f, 8f, 0xFFFEF3C7.toInt(), 0xFF10B981.toInt(), 0xFF9A3412.toInt(), District.RESIDENTIAL, 8f, 0f),
        WorldBuilding("b_fire", "Fire Station", BuildingType.FIRE_STATION, -76f, 64f, 15f, 12f, 9f, 0xFFB91C1C.toInt(), 0xFFF8FAFC.toInt(), 0xFF7F1D1D.toInt(), District.COMMERCIAL, 9f, 0f),
        WorldBuilding("b_bus_station", "Central Bus Terminal", BuildingType.BUS_STATION, -124f, 62f, 20f, 12f, 7.5f, 0xFF0F766E.toInt(), 0xFFCCFBF1.toInt(), 0xFF134E4A.toInt(), District.AIRPORT_TRANSIT, 12f, 0f),
        WorldBuilding("b_rail_station", "Metro Rail Station", BuildingType.RAILWAY_STATION, -28f, 108f, 26f, 13f, 10f, 0xFF4B5563.toInt(), 0xFFF59E0B.toInt(), 0xFF1F2937.toInt(), District.AIRPORT_TRANSIT, 0f, -8f),
        WorldBuilding("b_airport", "Sohan Airport Terminal", BuildingType.AIRPORT, -132f, 88f, 26f, 14f, 12f, 0xFFE2E8F0.toInt(), 0xFF0284C7.toInt(), 0xFF334155.toInt(), District.AIRPORT_TRANSIT, 0f, 9f),
        WorldBuilding("b_sky_north", "Emerald Tower", BuildingType.SKYSCRAPER, -76f, -108f, 18f, 16f, 40f, 0xFF1E3A5F.toInt(), 0xFF34D399.toInt(), 0xFF0F172A.toInt(), District.RESIDENTIAL, 0f, 10f),
        WorldBuilding("b_apt_2", "Riverview Heights", BuildingType.APARTMENT, 8f, -106f, 15f, 14f, 24f, 0xFF94A3B8.toInt(), 0xFFFDE68A.toInt(), 0xFF334155.toInt(), District.DOWNTOWN, 0f, 9f),

        // === BANGLADESH VILLAGE (East of river) ===
        WorldBuilding("b_mosque", "Shonar Village Mosque", BuildingType.MOSQUE, 74f, -62f, 15f, 14f, 11f, 0xFFF8FAFC.toInt(), 0xFF10B981.toInt(), 0xFFECFDF5.toInt(), District.VILLAGE, 0f, 9f),
        WorldBuilding("b_tea_stall", "Rahim's Cha Dokan", BuildingType.TEA_STALL, 68f, -16f, 8f, 7f, 4.5f, 0xFF92400E.toInt(), 0xFFF59E0B.toInt(), 0xFF475569.toInt(), District.MARKET, 0f, 5f),
        WorldBuilding("b_market_1", "Bazaar Grocery", BuildingType.MARKET_STALL, 68f, 18f, 9f, 7f, 4.8f, 0xFF047857.toInt(), 0xFFFDE68A.toInt(), 0xFF64748B.toInt(), District.MARKET, 0f, -5f),
        WorldBuilding("b_market_2", "Fish & Spice Stall", BuildingType.MARKET_STALL, 82f, 18f, 9f, 7f, 4.6f, 0xFF0E7490.toInt(), 0xFFE0F2FE.toInt(), 0xFF64748B.toInt(), District.MARKET, 0f, -5f),
        WorldBuilding("b_v_school", "Village Primary School", BuildingType.SCHOOL, 68f, 62f, 16f, 10f, 6.2f, 0xFFFDE68A.toInt(), 0xFF16A34A.toInt(), 0xFF475569.toInt(), District.VILLAGE, 0f, -7f),
        WorldBuilding("b_v_home1", "Karim's Tin House", BuildingType.VILLAGE_HOUSE, 82f, -18f, 9f, 8f, 4.5f, 0xFFE7E5E4.toInt(), 0xFF78350F.toInt(), 0xFF3F6212.toInt(), District.VILLAGE, 0f, 6f),
        WorldBuilding("b_v_home2", "Nusrat's Courtyard Home", BuildingType.VILLAGE_HOUSE, 122f, 62f, 10f, 8.5f, 4.8f, 0xFFF5EBE0.toInt(), 0xFFB45309.toInt(), 0xFF475569.toInt(), District.VILLAGE, 0f, -6f),
        WorldBuilding("b_v_home3", "Elder Rafiq House", BuildingType.VILLAGE_HOUSE, 138f, 62f, 9f, 8f, 4.6f, 0xFFD6CCC2.toInt(), 0xFF065F46.toInt(), 0xFF7F1D1D.toInt(), District.VILLAGE, 0f, -6f),
        WorldBuilding("b_barn", "Golden Harvest Barn", BuildingType.FARM_BARN, 122f, -92f, 14f, 10f, 7.5f, 0xFF991B1B.toInt(), 0xFFFDE68A.toInt(), 0xFF44403C.toInt(), District.FARMLAND, 0f, 7f),
        WorldBuilding("b_v_home4", "East Paddy Cottage", BuildingType.VILLAGE_HOUSE, 140f, -92f, 9f, 8f, 4.6f, 0xFFFED7AA.toInt(), 0xFF9A3412.toInt(), 0xFF334155.toInt(), District.FARMLAND, 0f, 6f),
    )

    // Props: trees, palms, banyan, lamp posts, boats, goalposts, bridge piers
    val props: List<WorldProp> = buildList {
        // City street lamps along West avenues
        val lampZs = listOf(-76f, -48f, -32f, -8f, 8f, 32f, 48f, 76f)
        for (z in lampZs) {
            add(WorldProp("lp_w1_$z", PropKind.LAMP_POST, -14f, z))
            add(WorldProp("lp_w2_$z", PropKind.LAMP_POST, -46f, z))
            add(WorldProp("lp_w3_$z", PropKind.LAMP_POST, 19f, z))
        }
        // Bridge lamps & piers
        for (bx in listOf(30f, 40f, 50f)) {
            add(WorldProp("bl_n_$bx", PropKind.LAMP_POST, bx, -46f))
            add(WorldProp("bl_s_$bx", PropKind.LAMP_POST, bx, 46f))
        }
        add(WorldProp("bp_1", PropKind.BRIDGE_PIER, 34f, -40f))
        add(WorldProp("bp_2", PropKind.BRIDGE_PIER, 46f, -40f))
        add(WorldProp("bp_3", PropKind.BRIDGE_PIER, 34f, 40f))
        add(WorldProp("bp_4", PropKind.BRIDGE_PIER, 46f, 40f))

        // River wooden country boats
        add(WorldProp("boat_1", PropKind.BOAT, 38f, -14f, 1.1f, 0.2f))
        add(WorldProp("boat_2", PropKind.BOAT, 44f, 12f, 1.2f, -0.35f))
        add(WorldProp("boat_3", PropKind.BOAT, 36f, 72f, 1.0f, 0.1f))
        add(WorldProp("boat_4", PropKind.BOAT, 42f, -76f, 1.15f, 0.25f))

        // Football goalposts in Central Park
        add(WorldProp("goal_w", PropKind.GOALPOST, -89f, -20f, 1f, 1.57f))
        add(WorldProp("goal_e", PropKind.GOALPOST, -63f, -20f, 1f, -1.57f))

        // City park trees & avenue trees
        val cityTrees = listOf(
            -95f to -34f, -95f to -6f, -58f to -34f, -58f to -6f,
            -16f to -46f, -40f to -46f, 18f to -46f, 18f to -8f,
            18f to 8f, 18f to 34f, -14f to 34f, -42f to 34f,
            -96f to 34f, -108f to -48f, -140f to -40f, -140f to 40f,
            -44f to 88f, -6f to 88f, 16f to 88f,
        )
        cityTrees.forEachIndexed { idx, (tx, tz) ->
            add(WorldProp("ctree_$idx", PropKind.TREE, tx, tz, 0.9f + (idx % 3) * 0.15f))
        }

        // Village coconut palms lining river & roads
        val palmCoords = listOf(
            58f to -54f, 58f to -28f, 58f to -8f, 58f to 8f, 58f to 26f, 58f to 52f, 58f to 78f,
            88f to -52f, 88f to -34f, 88f to 34f, 118f to -34f, 118f to 34f, 118f to -68f,
            152f to -40f, 152f to 0f, 152f to 40f, 152f to 72f, 70f to -86f, 96f to -86f,
        )
        palmCoords.forEachIndexed { idx, (px, pz) ->
            add(WorldProp("palm_$idx", PropKind.PALM, px, pz, 0.95f + (idx % 4) * 0.12f, idx * 0.9f))
        }

        // Iconic large village banyan trees & orchard trees
        add(WorldProp("banyan_1", PropKind.BANYAN, 66f, 0f - 48f, 1.3f))
        add(WorldProp("banyan_2", PropKind.BANYAN, 84f, 48f, 1.25f))
        add(WorldProp("vtree_1", PropKind.TREE, 128f, 44f, 1.2f))
        add(WorldProp("vtree_2", PropKind.TREE, 148f, 52f, 1.1f))
        add(WorldProp("vtree_3", PropKind.TREE, 108f, -86f, 1.15f))
        add(WorldProp("vtree_4", PropKind.TREE, 76f, 86f, 1.1f))
        add(WorldProp("vtree_5", PropKind.TREE, 104f, 86f, 1.2f))

        // Bazaar umbrellas
        add(WorldProp("umb_1", PropKind.STALL_UMBRELLA, 64f, 10f, 1f))
        add(WorldProp("umb_2", PropKind.STALL_UMBRELLA, 72f, 10f, 1f))
        add(WorldProp("umb_3", PropKind.STALL_UMBRELLA, 82f, 10f, 1f))

        // Park benches
        add(WorldProp("bench_1", PropKind.BENCH, 20f, -2f, 1f, 1.57f))
        add(WorldProp("bench_2", PropKind.BENCH, 20f, 6f, 1f, 1.57f))
        add(WorldProp("bench_3", PropKind.BENCH, 60f, -20f, 1f, 0f))
    }

    fun initialTrafficLights(): List<TrafficLightState> = listOf(
        TrafficLightState("tl_1", -8f, -40f, true),
        TrafficLightState("tl_2", -8f, 40f, false),
        TrafficLightState("tl_3", -52f, -40f, false),
        TrafficLightState("tl_4", -52f, 40f, true),
        TrafficLightState("tl_5", -52f, 0f, true),
    )

    val fastTravelPoints: List<FastTravelPoint> = listOf(
        FastTravelPoint("ft_downtown", "Downtown Tower", District.DOWNTOWN, -18f, -24f),
        FastTravelPoint("ft_mall", "Metro Shopping Mall", District.COMMERCIAL, -58f, 18f),
        FastTravelPoint("ft_hospital", "City Hospital", District.DOWNTOWN, -28f, 34f),
        FastTravelPoint("ft_garage", "Central Garage", District.RESIDENTIAL, -52f, -50f),
        FastTravelPoint("ft_airport", "Sohan Airport", District.AIRPORT_TRANSIT, -124f, 102f),
        FastTravelPoint("ft_park", "Central Football Park", District.COMMERCIAL, -76f, -34f),
        FastTravelPoint("ft_ghat", "Padma Fishing Ghat", District.RIVERSIDE, 58f, 0f),
        FastTravelPoint("ft_tea", "Rahim's Cha Dokan", District.MARKET, 68f, -8f),
        FastTravelPoint("ft_mosque", "Shonar Mosque", District.VILLAGE, 74f, -49f),
        FastTravelPoint("ft_paddies", "Emerald Rice Paddies", District.FARMLAND, 108f, -18f),
        FastTravelPoint("ft_cricket", "Village Cricket Ground", District.VILLAGE, 100f, 48f),
    )

    fun initialVehicles(): List<VehicleEntity> = listOf(
        VehicleEntity("veh_sports_1", VehicleType.SPORTS, -10f, 0f, -36f, yaw = 1.57f, color = 0xFFEF4444.toInt(), owned = true),
        VehicleEntity("veh_sedan_1", VehicleType.SEDAN, -46f, 0f, -56f, yaw = 0f, color = 0xFF3B82F6.toInt(), owned = true),
        VehicleEntity("veh_suv_1", VehicleType.SUV, -48f, 0f, 18f, yaw = 0f, color = 0xFF10B981.toInt(), owned = false),
        VehicleEntity("veh_truck_1", VehicleType.TRUCK, -108f, 0f, 46f, yaw = 1.57f, color = 0xFFF59E0B.toInt(), owned = false),
        VehicleEntity("veh_bus_1", VehicleType.BUS, -106f, 0f, 64f, yaw = 0f, color = 0xFF0EA5E9.toInt(), owned = false),
        VehicleEntity("veh_moto_1", VehicleType.MOTORCYCLE, 20f, 0f, -40f, yaw = 1.57f, color = 0xFFF97316.toInt(), owned = false),
        VehicleEntity("veh_bike_1", VehicleType.BICYCLE, 64f, 0f, -6f, yaw = 0f, color = 0xFF22C55E.toInt(), owned = true),
        VehicleEntity("veh_police_1", VehicleType.POLICE, -4f, 0f, 52f, yaw = 3.14f, color = 0xFF1E3A8A.toInt(), owned = false),
        VehicleEntity("veh_ambulance_1", VehicleType.AMBULANCE, -16f, 0f, 24f, yaw = 1.57f, color = 0xFFF8FAFC.toInt(), owned = false),
        VehicleEntity("veh_sedan_2", VehicleType.SEDAN, 76f, 0f, 36f, yaw = -1.57f, color = 0xFFA855F7.toInt(), owned = false),
    )

    // 32 unique named characters across all 12 roles (City + Bangladesh Village)
    fun initialNpcs(): List<NpcEntity> = listOf(
        NpcEntity("npc_1", "Rahim Uddin", NpcRole.SHOPKEEPER, 68f, -10f, 0f, 82f, -12f, 68f, -10f, 0xFFB07240.toInt(), 0xFFF59E0B.toInt(), 0xFF4B5563.toInt(), 0xFF1F1A17.toInt(), 1.0f, "Assalamu Alaikum! Fresh hot cha is ready at the stall."),
        NpcEntity("npc_2", "Dr. Ayesha Khan", NpcRole.DOCTOR, -24f, 30f, 0f, -110f, -18f, -24f, 30f, 0xFFD99E72.toInt(), 0xFFF8FAFC.toInt(), 0xFF0EA5E9.toInt(), 0xFF1E1B18.toInt(), 0.96f, "Stay hydrated and eat balanced meals to keep your energy up!"),
        NpcEntity("npc_3", "Officer Kamal", NpcRole.POLICE, -4f, 44f, 0f, -2f, 62f, -4f, 44f, 0xFFA66B38.toInt(), 0xFF1E3A8A.toInt(), 0xFF1E293B.toInt(), 0xFF111111.toInt(), 1.04f, "Follow the traffic signals at Downtown intersections."),
        NpcEntity("npc_4", "Karim Mia", NpcRole.FARMER, 102f, -16f, 1.57f, 82f, -12f, 102f, -16f, 0xFF9E6234.toInt(), 0xFF15803D.toInt(), 0xFF78350F.toInt(), 0xFF231F1D.toInt(), 0.98f, "Golden monsoon rice is growing lush this season!"),
        NpcEntity("npc_5", "Nusrat Jahan", NpcRole.TEACHER, 68f, 52f, 3.14f, 122f, 54f, 68f, 52f, 0xFFD29368.toInt(), 0xFFEC4899.toInt(), 0xFF1E293B.toInt(), 0xFF1B1614.toInt(), 0.95f, "Education connects our village with the modern city."),
        NpcEntity("npc_6", "Tanvir Ahmed", NpcRole.DRIVER, -50f, -42f, 0f, -112f, 56f, -50f, -42f, 0xFFB87948.toInt(), 0xFF0284C7.toInt(), 0xFF334155.toInt(), 0xFF18181B.toInt(), 1.02f, "Need a ride? Check the Jobs menu for Taxi and Bus shifts!"),
        NpcEntity("npc_7", "Fatima Begum", NpcRole.CHEF, 0f, 20f, -1.57f, 76f, 12f, 0f, 20f, 0xFFC58A5E.toInt(), 0xFFF97316.toInt(), 0xFF1E293B.toInt(), 0xFF1A1614.toInt(), 0.95f, "Try our special Padma Biryani inside the Diner!"),
        NpcEntity("npc_8", "Rafiq Elder", NpcRole.ELDER, 74f, -48f, 0f, 138f, 54f, 74f, -48f, 0xFFAD7446.toInt(), 0xFFF1F5F9.toInt(), 0xFF94A3B8.toInt(), 0xFFD1D5DB.toInt(), 0.92f, "Peaceful morning near Shonar Mosque. Walk softly, my friend."),
        NpcEntity("npc_9", "Sumon Roy", NpcRole.MECHANIC, -52f, -54f, 0f, -68f, -54f, -52f, -54f, 0xFF9A6136.toInt(), 0xFFEA580C.toInt(), 0xFF1E293B.toInt(), 0xFF111111.toInt(), 1.03f, "Swing by Central Garage anytime for repairs or fuel!"),
        NpcEntity("npc_10", "Prof. Hasan", NpcRole.TEACHER, -110f, -60f, 1.57f, -112f, -20f, -110f, -60f, 0xFFC28654.toInt(), 0xFF475569.toInt(), 0xFF0F172A.toInt(), 0xFF6B7280.toInt(), 0.99f, "Welcome to City College! Science and commerce thrive here."),
        NpcEntity("npc_11", "Farhana Islam", NpcRole.SHOPKEEPER, -60f, 20f, 1.57f, -108f, -18f, -60f, 20f, 0xFFD69A6F.toInt(), 0xFF8B5CF6.toInt(), 0xFF1E293B.toInt(), 0xFF1C1917.toInt(), 0.96f, "Everything from fresh snacks to fuel cans is in stock!"),
        NpcEntity("npc_12", "Shakib Al Mamun", NpcRole.CITIZEN, 98f, 56f, 0f, 82f, 24f, 98f, 56f, 0xFFB87B4A.toInt(), 0xFF16A34A.toInt(), 0xFFF8FAFC.toInt(), 0xFF111827.toInt(), 1.01f, "Ready for a cricket match on the village pitch?"),
        NpcEntity("npc_13", "Mitu Akter", NpcRole.CHILD, 76f, 44f, 0f, 80f, -10f, 76f, 44f, 0xFFD0946A.toInt(), 0xFFF43F5E.toInt(), 0xFFFDE047.toInt(), 0xFF1C1917.toInt(), 0.72f, "I love watching boats sail under the big bridge!"),
        NpcEntity("npc_14", "Raju Das", NpcRole.CHILD, -74f, -22f, 1.57f, -110f, 18f, -74f, -22f, 0xFFB97D4D.toInt(), 0xFF38BDF8.toInt(), 0xFF1E293B.toInt(), 0xFF111111.toInt(), 0.74f, "Kick the football into the goal at Central Park!"),
        NpcEntity("npc_15", "Imran Hossain", NpcRole.WORKER, -92f, -38f, 0f, -108f, -28f, -92f, -38f, 0xFF9F6438.toInt(), 0xFFFACC15.toInt(), 0xFF334155.toInt(), 0xFF18181B.toInt(), 1.05f, "New skyscrapers are rising fast in City Heights."),
        NpcEntity("npc_16", "Jamil Chowdhury", NpcRole.CITIZEN, -20f, -12f, 0f, -108f, 20f, -20f, -12f, 0xFFC58A5C.toInt(), 0xFF14B8A6.toInt(), 0xFF1E293B.toInt(), 0xFF27272A.toInt(), 1.0f, "Downtown looks incredible at golden hour."),
        NpcEntity("npc_17", "Salma Khatun", NpcRole.FARMER, 134f, -16f, -1.57f, 140f, -82f, 134f, -16f, 0xFFBA7C4A.toInt(), 0xFF84CC16.toInt(), 0xFF78350F.toInt(), 0xFF1C1917.toInt(), 0.94f, "We harvest early before the afternoon monsoon showers."),
        NpcEntity("npc_18", "Babul Sarker", NpcRole.DRIVER, -108f, 58f, 1.57f, -116f, 64f, -108f, 58f, 0xFFA2683B.toInt(), 0xFF0EA5E9.toInt(), 0xFF1E293B.toInt(), 0xFF18181B.toInt(), 1.01f, "City Bus departures run every hour from Terminal 1."),
        NpcEntity("npc_19", "Nadia Rahman", NpcRole.CITIZEN, 2f, -62f, -1.57f, -80f, -60f, 2f, -62f, 0xFFD99F76.toInt(), 0xFF6366F1.toInt(), 0xFF0F172A.toInt(), 0xFF1E1B18.toInt(), 0.96f, "Deposit your cash at National Bank so it grows safely."),
        NpcEntity("npc_20", "Officer Tariq", NpcRole.POLICE, -46f, 2f, 3.14f, 6f, 62f, -46f, 2f, 0xFFA96D3E.toInt(), 0xFF1D4ED8.toInt(), 0xFF1E293B.toInt(), 0xFF111111.toInt(), 1.03f, "All clear on Metro Avenue. Drive safe!"),
        NpcEntity("npc_21", "Amina Bibi", NpcRole.ELDER, 62f, -24f, 1.57f, 82f, -12f, 62f, -24f, 0xFFB37A4D.toInt(), 0xFFE2E8F0.toInt(), 0xFF64748B.toInt(), 0xFFE5E7EB.toInt(), 0.91f, "Evening breeze off the Padma river cools the whole village."),
        NpcEntity("npc_22", "Sajib Mia", NpcRole.SHOPKEEPER, 78f, 12f, 0f, 122f, 54f, 78f, 12f, 0xFFAA6E3E.toInt(), 0xFF06B6D4.toInt(), 0xFF334155.toInt(), 0xFF171717.toInt(), 0.98f, "Fresh river fish and spices straight from the ghat!"),
        NpcEntity("npc_23", "Rina Begum", NpcRole.SHOPKEEPER, -76f, -54f, 0f, -108f, -50f, -76f, -54f, 0xFFD1956B.toInt(), 0xFF10B981.toInt(), 0xFF334155.toInt(), 0xFF1E1B18.toInt(), 0.95f, "Green Supermarket has cold water bottles and energy drinks."),
        NpcEntity("npc_24", "Sohel Rana", NpcRole.WORKER, -24f, 54f, 0f, -40f, 60f, -24f, 54f, 0xFF9C6034.toInt(), 0xFF22C55E.toInt(), 0xFF1E293B.toInt(), 0xFF111111.toInt(), 1.06f, "Hit the gym to boost your stamina before racing!"),
        NpcEntity("npc_25", "Mehedi Hasan", NpcRole.CITIZEN, -126f, 100f, 0f, -126f, 72f, -126f, 100f, 0xFFBE8252.toInt(), 0xFF0284C7.toInt(), 0xFF334155.toInt(), 0xFF1C1917.toInt(), 1.0f, "Flights departing from Sohan International Airport."),
        NpcEntity("npc_26", "Tania Akter", NpcRole.DOCTOR, -36f, 18f, 1.57f, -108f, -18f, -36f, 18f, 0xFFD89D73.toInt(), 0xFFF8FAFC.toInt(), 0xFFEF4444.toInt(), 0xFF1C1917.toInt(), 0.95f, "Hospital clinic is open 24/7 for checkups and first aid."),
        NpcEntity("npc_27", "Kabir Alam", NpcRole.ELDER, -24f, 94f, -1.57f, -42f, 92f, -24f, 94f, 0xFFB07548.toInt(), 0xFFA16207.toInt(), 0xFF475569.toInt(), 0xFFD4D4D8.toInt(), 0.93f, "Remember when only boats crossed before the two bridges?"),
        NpcEntity("npc_28", "Liton Barua", NpcRole.CHEF, 72f, -20f, 0f, 80f, 18f, 72f, -20f, 0xFFB77B4B.toInt(), 0xFFD97706.toInt(), 0xFF1E293B.toInt(), 0xFF18181B.toInt(), 0.99f, "Sweet ginger milk tea is the pride of Shonar Village!"),
        NpcEntity("npc_29", "Arifuzzaman", NpcRole.FARMER, 118f, -82f, 0f, 140f, -84f, 118f, -82f, 0xFFA56A3B.toInt(), 0xFF16A34A.toInt(), 0xFF57534E.toInt(), 0xFF18181B.toInt(), 1.02f, "Harvest barn is open for farm deliveries."),
        NpcEntity("npc_30", "Purnima Sen", NpcRole.CITIZEN, 58f, 2f, -1.57f, 84f, 16f, 58f, 2f, 0xFFCD9268.toInt(), 0xFFA855F7.toInt(), 0xFF0F172A.toInt(), 0xFF1E1B18.toInt(), 0.94f, "Cast your fishing line at the Padma Ghat pier!"),
        NpcEntity("npc_31", "Zahirul Haque", NpcRole.DRIVER, -12f, -38f, 1.57f, 4f, -24f, -12f, -38f, 0xFFAD7142.toInt(), 0xFFEF4444.toInt(), 0xFF1E293B.toInt(), 0xFF111111.toInt(), 1.0f, "Want to race me across the North Bridge?"),
        NpcEntity("npc_32", "Shirin Sultana", NpcRole.WORKER, -8f, -88f, 0f, 4f, -96f, -8f, -88f, 0xFFD59B70.toInt(), 0xFFF43F5E.toInt(), 0xFF334155.toInt(), 0xFF1C1917.toInt(), 0.95f, "Riverview Heights is a great place to invest."),
    )
}
