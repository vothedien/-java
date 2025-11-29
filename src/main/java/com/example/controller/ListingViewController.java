package com.example.controller;

import com.example.model.*;
import com.example.repository.*;
import com.example.service.IListingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/member/listings")
@RequiredArgsConstructor
public class ListingViewController {

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final BatteryRepository batteryRepository;
    private final IListingService listingService;
    private final ListingImageRepository listingImageRepository;

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("vehicle", new Vehicle());
        model.addAttribute("battery", new Battery());
        return "listing_create";
    }

    private BigDecimal parsePrice(String input) {
        if (input == null || input.isBlank()) return BigDecimal.ZERO;
        String cleaned = input.replace(".", "").replace(",", "").trim();
        return new BigDecimal(cleaned);
    }

    @PostMapping("/create/vehicle")
    public String createVehicle(
            Principal principal,
            @ModelAttribute Vehicle vehicle,
            @RequestParam("listingTitle") String title,
            @RequestParam("listingDescription") String description,
            @RequestParam("listingPrice") String priceStr,
            @RequestParam("images") List<MultipartFile> images
    ) {
        User owner = userRepository.findByEmail(principal.getName());

        vehicle.setOwner(owner);
        vehicle.setStatus("ACTIVE");
        Vehicle savedVehicle = vehicleRepository.save(vehicle);

        Listing listing = new Listing();
        listing.setUser(owner);
        listing.setVehicle(savedVehicle);
        listing.setTitle(title);
        listing.setDescription(description);
        listing.setPrice(parsePrice(priceStr));
        listing.setStatus("PENDING");
        listing.setCreatedAt(LocalDateTime.now());

        Listing savedListing = listingService.createListing(listing);

        if (images != null && !images.isEmpty() && !images.get(0).isEmpty()) {
            listingService.uploadImages(savedListing.getListingID(), images);
        }

        return "redirect:/member/vehicles/my";    
    }

    @PostMapping("/create/battery")
    public String createBattery(
            Principal principal,
            @ModelAttribute Battery battery,
            @RequestParam("listingTitle") String title,
            @RequestParam("listingDescription") String description,
            @RequestParam("listingPrice") String priceStr,
            @RequestParam("images") List<MultipartFile> images
    ) {
        User owner = userRepository.findByEmail(principal.getName());

        battery.setOwner(owner);
        battery.setStatus("ACTIVE");
        Battery savedBattery = batteryRepository.save(battery);

        Listing listing = new Listing();
        listing.setUser(owner);
        listing.setBattery(savedBattery);
        listing.setTitle(title);
        listing.setDescription(description);
        listing.setPrice(parsePrice(priceStr));
        listing.setStatus("PENDING");
        listing.setCreatedAt(LocalDateTime.now());

        Listing savedListing = listingService.createListing(listing);

        if (images != null && !images.isEmpty() && !images.get(0).isEmpty()) {
            listingService.uploadImages(savedListing.getListingID(), images);
        }

    return "redirect:/member/batteries/my";
    }
    @DeleteMapping("/delete/{id}")
    @ResponseBody
    public String deleteListing(@PathVariable Long id, Principal principal) {

        Listing listing = listingService.findById(id);

        if (!listing.getUser().getEmail().equals(principal.getName())) {
            return "NOT_OWNER";
        }

        listingService.deleteListing(id);
        return "OK";
    }
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model, Principal principal) {
        Listing l = listingService.findById(id);

        if (!l.getUser().getEmail().equals(principal.getName())) {
            return "redirect:/";
        }

        model.addAttribute("listing", l);
        return "listing_edit";
    }
    @PostMapping("/update/{id}")
    public String updateListing(
            @PathVariable Long id,
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("price") String priceStr,
            @RequestParam("images") List<MultipartFile> images,
            Principal principal
    ) {
        Listing existing = listingService.findById(id);

        if (!existing.getUser().getEmail().equals(principal.getName())) {
            return "redirect:/";
        }

        existing.setTitle(title);
        existing.setDescription(description);
        existing.setPrice(parsePrice(priceStr));

        listingService.updateListing(id, existing);

        if (images != null && !images.isEmpty() && !images.get(0).isEmpty()) {
            listingService.uploadImages(id, images);
        }

        if (existing.getVehicle() != null) {
            return "redirect:/member/vehicles/my";
        }
        return "redirect:/member/batteries/my";
    }


    @DeleteMapping("/image/delete/{imgId}")
    @ResponseBody
    public String deleteImage(@PathVariable Long imgId, Principal principal) {
        ListingImage img = listingImageRepository.findById(imgId).orElse(null);
        if (img == null) return "NOT_FOUND";

        if (!img.getListing().getUser().getEmail().equals(principal.getName())) {
            return "NOT_OWNER";
        }

        listingService.deleteImage(imgId);
        return "OK";
    }
    

}
