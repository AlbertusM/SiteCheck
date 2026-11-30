package com.sitecheck.app.data.repository

enum class AuditTemplate(
    val displayName: String,
    val description: String,
    val defaultItems: List<String>
) {
    GENERAL_SAFETY(
        displayName = "General Safety",
        description = "Core workplace & facility OHS walkthrough",
        defaultItems = listOf(
            "Emergency exits unobstructed & clearly signed",
            "Fire extinguishers inspected, tagged & accessible",
            "Electrical panels & circuit breakers labeled and enclosed",
            "Walkways, stairs & handrails free of slip/trip hazards",
            "First-aid kit stocked & site safety signage visible"
        )
    ),
    FIRE_COMPLIANCE(
        displayName = "Fire Compliance",
        description = "Fire suppression, alarm & evacuation readiness",
        defaultItems = listOf(
            "Fire alarm control panel clear of fault indicators",
            "Sprinkler heads unobstructed with 450mm clearance",
            "Fire doors self-closing, latched & free of wedges",
            "Emergency exit lighting operational on battery test",
            "Flammable liquids stored in rated safety cabinets"
        )
    ),
    PROPERTY_HANDOVER(
        displayName = "Property Handover",
        description = "Tenant move-in / move-out condition audit",
        defaultItems = listOf(
            "Walls, ceilings & paintwork free of cracks or damp",
            "Doors, windows, locks & keys functioning properly",
            "Plumbing fixtures, taps & drains free of leaks",
            "DB board, light fittings & wall sockets tested",
            "Flooring, cabinetry & exterior perimeter clean"
        )
    ),
    BLANK_AUDIT(
        displayName = "Blank Audit",
        description = "Start empty and add custom items on site",
        defaultItems = emptyList()
    )
}