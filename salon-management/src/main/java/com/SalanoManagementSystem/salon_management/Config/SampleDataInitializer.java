package com.SalanoManagementSystem.salon_management.Config;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Model.StaffServiceAssignment;
import com.SalanoManagementSystem.salon_management.Model.Stylist;
import com.SalanoManagementSystem.salon_management.Repository.SalonServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StaffServiceRepository;
import com.SalanoManagementSystem.salon_management.Repository.StylistRepository;

@Configuration
public class SampleDataInitializer {
	@Bean
	ApplicationRunner initializeSampleCatalog(
			SalonServiceRepository services,
			StylistRepository stylists,
			StaffServiceRepository assignments) {
		return args -> {
			if (services.count() == 0) {
				services.saveAll(List.of(
						new SalonService("Haircut & Wash", "Hair", new BigDecimal("5000"), 30,
								"Professional haircuts, wash, shape and finish.",
								"https://images.pexels.com/photos/7388936/pexels-photo-7388936.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Nails Care & Gel Polish", "Beauty", new BigDecimal("10000"), 60,
								"Manicure care, gel polish, and nail art.",
								"https://images.unsplash.com/photo-1632345031435-8727f6897d53?auto=format&fit=crop&w=900&q=80", true),
						new SalonService("Glam & Soft Makeup", "Beauty", new BigDecimal("20000"), 60,
								"A polished glam or natural look for your occasion.",
								"https://images.pexels.com/photos/7446906/pexels-photo-7446906.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Protective Braids", "Hair", new BigDecimal("25000"), 180,
								"Protective braiding, knotless and box braids styled to suit you.",
								"https://images.pexels.com/photos/36441633/pexels-photo-36441633.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Dreadlocks Care & Retwist", "Hair", new BigDecimal("50000"), 180,
								"Loc installation, maintenance, interlocking and style refresh.",
								"https://images.pexels.com/photos/16736032/pexels-photo-16736032.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Organic Glow Facial", "Skin", new BigDecimal("15000"), 60,
								"A relaxing skin-care, exfoliating and deep glow treatment.",
								"https://images.unsplash.com/photo-1570172619644-dfd03ed5d881?auto=format&fit=crop&w=900&q=80", true),
						new SalonService("Natural Hair Hydration", "Hair", new BigDecimal("20000"), 120,
								"Care, deep hydration, and styling for natural textures.",
								"https://images.pexels.com/photos/8342801/pexels-photo-8342801.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Bridal Styling & Beauty", "Occasion", new BigDecimal("80000"), 180,
								"Special-occasion styling and bridal beauty preparation.",
								"https://images.pexels.com/photos/2065195/pexels-photo-2065195.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Men's Luxury Grooming", "Hair", new BigDecimal("5000"), 40,
								"Beard trim, hairline shaping and haircut grooming.",
								"https://images.pexels.com/photos/7388968/pexels-photo-7388968.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Classic Men's Haircut", "Hair", new BigDecimal("3000"), 30,
								"Classic taper fade, scissor work, and clean neck shave.",
								"https://images.pexels.com/photos/1805600/pexels-photo-1805600.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Children's Haircut", "Hair", new BigDecimal("2000"), 20,
								"Gentle and patient haircut for kids.",
								"https://images.pexels.com/photos/7388936/pexels-photo-7388936.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Hot Towel Beard Shave", "Hair", new BigDecimal("1500"), 20,
								"Professional hot-towel beard trim and razor shave.",
								"https://images.pexels.com/photos/2040189/pexels-photo-2040189.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Silk Press & Hair Styling", "Hair", new BigDecimal("4000"), 45,
								"Thermal silk press, curling, blow-dry or custom updos.",
								"https://images.pexels.com/photos/7388971/pexels-photo-7388971.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Amasunzu Signature Haircut", "Hair", new BigDecimal("8000"), 45,
								"Traditional Rwandan Amasunzu-inspired precision sculpting and modern fade finish.",
								"https://images.pexels.com/photos/1805600/pexels-photo-1805600.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Gusuka Ibisuko (Rwandan Braids)", "Hair", new BigDecimal("22000"), 150,
								"Neat, tension-free traditional Rwandan ibisuko and knotless cornrow braiding.",
								"https://images.pexels.com/photos/36441633/pexels-photo-36441633.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Umukenyero & Gusaba Bridal Prep", "Occasion", new BigDecimal("65000"), 150,
								"Complete traditional Gusaba & Umukenyero beauty prep, hair styling, and radiant makeup.",
								"https://images.pexels.com/photos/2065195/pexels-photo-2065195.jpeg?auto=compress&cs=tinysrgb&w=900", true),
						new SalonService("Ikibabi & Shea Glow Facial", "Skin", new BigDecimal("18000"), 60,
								"Soothing Rwandan botanicals, shea butter hydration, and herbal steam facial.",
								"https://images.unsplash.com/photo-1570172619644-dfd03ed5d881?auto=format&fit=crop&w=900&q=80", true)));
			}
			if (stylists.count() == 0) {
				stylists.saveAll(List.of(
						new Stylist("Jean Claude Mugabo", "Hair Stylist", "+250 788 111 222",
								"Expert in haircuts, styling, and hair care treatment.",
								"https://images.unsplash.com/photo-1562322140-8baeececf3df?auto=format&fit=crop&w=600&q=80", 4.9, true),
						new Stylist("Marie Claire Uwimana", "Braider", "+250 788 222 333",
								"Specialist in protective braids and knotless styles.",
								"https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&w=600&q=80", 4.8, true),
						new Stylist("Sarah Ingabire", "Nail Artist", "+250 788 333 444",
								"Creative nail art, gel manicures, and extensions.",
								"https://images.unsplash.com/photo-1580618672591-eb180b1a973f?auto=format&fit=crop&w=600&q=80", 4.9, true)));
			}
			if (assignments.count() == 0) {
				List<Stylist> allStylists = stylists.findAll();
				List<SalonService> allServices = services.findAll();
				if (!allStylists.isEmpty() && !allServices.isEmpty()) {
					Map<String, SalonService> byName = new LinkedHashMap<>();
					for (SalonService service : allServices) {
						byName.put(service.getName().toLowerCase(), service);
					}
					Map<String, List<String>> defaults = Map.of(
							"jean", List.of("Haircut & Wash", "Dreadlocks Care & Retwist", "Men's Luxury Grooming",
									"Classic Men's Haircut", "Children's Haircut", "Hot Towel Beard Shave",
									"Silk Press & Hair Styling", "Amasunzu Signature Haircut"),
							"marie", List.of("Protective Braids", "Natural Hair Hydration",
									"Silk Press & Hair Styling", "Gusuka Ibisuko (Rwandan Braids)"),
							"sarah", List.of("Nails Care & Gel Polish", "Glam & Soft Makeup",
									"Organic Glow Facial", "Bridal Styling & Beauty",
									"Umukenyero & Gusaba Bridal Prep", "Ikibabi & Shea Glow Facial"));

					int created = 0;
					for (Stylist stylist : allStylists) {
						String lower = stylist.getName().toLowerCase();
						for (var entry : defaults.entrySet()) {
							if (lower.contains(entry.getKey())) {
								for (String serviceName : entry.getValue()) {
									SalonService matched = byName.get(serviceName.toLowerCase());
									if (matched != null) {
										assignments.save(new StaffServiceAssignment(stylist, matched));
										created++;
									}
								}
							}
						}
					}
					if (created == 0) {
						assignments.save(new StaffServiceAssignment(allStylists.get(0), allServices.get(0)));
					}
				}
			}
		};
	}
}
