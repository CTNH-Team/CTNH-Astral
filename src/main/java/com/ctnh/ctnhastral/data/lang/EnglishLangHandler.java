package com.ctnh.ctnhastral.data.lang;

import com.tterrag.registrate.providers.RegistrateLangProvider;

public class EnglishLangHandler {

    public static void init(RegistrateLangProvider provider) {
        provider.add("emi.ctnhastral.vein.both", "Shallow and deep");
        provider.add("emi.ctnhastral.vein.deep", "Deep");
        provider.add("emi.ctnhastral.vein.tube", "Near tube floor");
        provider.add("emi.ctnhastral.vein.deep_bedrock", "Bedrock: deep only");
        provider.add("emi.ctnhastral.vein.bedrock", "Bedrock: possible");
        provider.add("biome.ctnhastral.moon_crater", "Lunar Crater");
        provider.add("biome.ctnhastral.moon_canyon", "Moonscar Canyon");
        provider.add("biome.ctnhastral.moon_shadow_icefield", "Shadowed Icefield");
        provider.add("biome.ctnhastral.moon_highlands", "Lunar Highlands");
        provider.add("biome.ctnhastral.moon_wasteland", "Lunar Wasteland");
        provider.add("biome.ctnhastral.moon_silicon_plains", "Silicon Plains");
        provider.add("biome.ctnhastral.moon_basalt_plateau", "Basalt Plateau");
        provider.add("biome.ctnhastral.moon_lava_tubes", "Lunar Lava Tubes");
        provider.add("structure.ctnhastral.moon_subsurface_sea", "Subsurface Salt Sea");
        provider.add("biome.ctnhastral.moonlight_desert", "Moonlight Desert");
        provider.add("gas.ctnhastral.oxygen", "Oxygen");
        provider.add("gas.ctnhastral.nitrogen", "Nitrogen");
        provider.add("gas.ctnhastral.carbon_dioxide", "Carbon Dioxide");
        provider.add("enchantment.ctnhastral.vacuum_seal.desc",
                "Protects you from vacuum damage. Note: All equipped items must have this enchantment to take effect");
        provider.add("celestial_body.ctnhastral.sol", "Sol");
        provider.add("celestial_body.ctnhastral.sol.desc", "The star at the center of the solar system");
        provider.add("celestial_body.ctnhastral.earth", "Earth");
        provider.add("celestial_body.ctnhastral.earth.desc", "A homeworld with a breathable atmosphere");
        provider.add("celestial_body.ctnhastral.moon", "Moon");
        provider.add("celestial_body.ctnhastral.moon.desc", "A rocky satellite without natural oxygen");
        provider.add("celestial_body.ctnhastral.mars", "Mars");
        provider.add("celestial_body.ctnhastral.mars.desc", "A cold, thin-aired red planet");
        provider.add("celestial_body.ctnhastral.venus", "Venus");
        provider.add("celestial_body.ctnhastral.venus.desc", "A hot, high-pressure planet");
        provider.add("celestial_body.ctnhastral.astral_planet", "Astral Planet");
        provider.add("celestial_body.ctnhastral.astral_planet.desc",
                "An astral world far beyond the solar system");
        provider.add("celestial_body.ctnhastral.astral_orbit", "Astral Orbit");
        provider.add("celestial_body.ctnhastral.astral_orbit.desc",
                "Orbital space above the astral planet");
        provider.add("gui.ctnhastral.celestial_map", "Celestial Map");
        provider.add("gui.ctnhastral.celestial_map.origin", "Current location: %s");
        provider.add("gui.ctnhastral.celestial_map.origin_unknown", "Current location: Unknown");
        provider.add("gui.ctnhastral.celestial_map.select", "Select a destination, then click Travel");
        provider.add("gui.ctnhastral.celestial_map.travel", "Travel");
        provider.add("gui.ctnhastral.celestial_map.travelling", "Travelling…");
        provider.add("gui.ctnhastral.celestial_map.land_here", "Land on the current planet (no extra fuel)");
        provider.add("gui.ctnhastral.celestial_map.unavailable", "This body cannot be visited");
        provider.add("gui.ctnhastral.celestial_map.fuel", "Fuel required: %s mB / remaining: %s mB");
        provider.add("gui.ctnhastral.celestial_map.insufficient_fuel", "Unreachable: need %s mB, remaining %s mB");
        provider.add("gui.ctnhastral.celestial_map.delta_v", "Required Δv: %s m/s (fuel tier %s recommended)");
        provider.add("message.ctnhastral.invalid_destination", "The destination is invalid or the map expired");
        provider.add("gtceu.medical_condition.hypoxia_mild", "Mild Hypoxia");
        provider.add("gtceu.medical_condition.hypoxia_severe", "Severe Hypoxia");
        provider.add("gtceu.medical_condition.hypothermia", "Hypothermia");
        provider.add("gtceu.medical_condition.hyperthermia", "Hyperthermia");
        provider.add("death.attack.gtceu.medical_condition/hypoxia_mild", "%1$s suffocated from hypoxia");
        provider.add("death.attack.gtceu.medical_condition/hypoxia_severe",
                "%1$s lost consciousness in severe hypoxia");
        provider.add("death.attack.gtceu.medical_condition/hypothermia", "%1$s froze to death");
        provider.add("death.attack.gtceu.medical_condition/hyperthermia", "%1$s died of heat stroke");
    }
}
