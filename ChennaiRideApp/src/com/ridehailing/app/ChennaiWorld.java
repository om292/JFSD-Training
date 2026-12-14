package com.ridehailing.app;

import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.ChennaiPlaces;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.service.CaptainService;
import com.ridehailing.service.CustomerService;

import java.time.LocalDateTime;
import java.util.List;

public class ChennaiWorld {

    private final CustomerService customerService;
    private final CaptainService captainService;

    public ChennaiWorld(CaptainService captainService, LocalDateTime startTime)
            throws RideHailingException {
        this(new CustomerService(), captainService, startTime);
    }

    public ChennaiWorld(CustomerService customerService,
                        CaptainService captainService,
                        LocalDateTime startTime)
            throws RideHailingException {

        this.customerService = customerService;
        this.captainService = captainService;
        seedCustomers();
        seedCaptains(startTime);
    }

    private void seedCustomers() {
        Customer c1 = new Customer(
                "Arun", "+91 98401 23001",
                ChennaiPlaces.EGMORE, "arun@okhdfcbank"
        );
        c1.topUpWallet(Money.of(2000));

        Customer c2 = new Customer(
                "Priya", "+91 98401 23002",
                ChennaiPlaces.T_NAGAR, "priya@okicici"
        );
        c2.topUpWallet(Money.of(1500));

        Customer c3 = new Customer(
                "Karthik", "+91 98401 23003",
                ChennaiPlaces.KOYAMBEDU, "karthik@oksbi"
        );
        c3.topUpWallet(Money.of(1000));

        Customer c4 = new Customer(
                "Divya", "+91 98401 23004",
                ChennaiPlaces.PERUNGUDI, "divya@okaxis"
        );
        c4.topUpWallet(Money.of(800));

        Customer c5 = new Customer(
                "Meera", "+91 98401 23005",
                ChennaiPlaces.CHENNAI_CENTRAL, "meera@okicici"
        );
        c5.topUpWallet(Money.of(500));

        customerService.registerCustomer(c1);
        customerService.registerCustomer(c2);
        customerService.registerCustomer(c3);
        customerService.registerCustomer(c4);
        customerService.registerCustomer(c5);
    }

    private void seedCaptains(LocalDateTime startTime)
            throws RideHailingException {

        // BIKE captains
        addCaptain(new Captain(
                "Ravi", "+91 98401 23101",
                ChennaiPlaces.EGMORE,
                new Bike("TN-09-AB-1001", "Hero Splendor")
        ), startTime, true);

        addCaptain(new Captain(
                "Mani", "+91 98401 23102",
                ChennaiPlaces.T_NAGAR,
                new Bike("TN-09-AB-1002", "Honda Shine")
        ), startTime, true);

        // AUTO captains (Suresh at Koyambedu; Bala existing captain with opening dues > 450 & past ratings)
        addCaptain(new Captain(
                "Suresh", "+91 98401 23103",
                ChennaiPlaces.KOYAMBEDU,
                new Auto("TN-09-CD-1003", "Bajaj RE")
        ), startTime, true);

        Captain highDuesCaptain = new Captain(
                "CAP-2099", "Bala", "+91 98401 23104",
                ChennaiPlaces.PERUNGUDI,
                new Auto("TN-09-CD-1004", "Piaggio Auto"),
                40.0,
                List.of(3, 4, 3, 4, 4), // 5 ratings, avg 3.6 (< 4.0 => flagged)
                Money.of(460)            // Crosses Rs.500 after his next cash ride
        );
        addCaptain(highDuesCaptain, startTime, true);

        addCaptain(new Captain(
                "Ganesh", "+91 98401 23109",
                ChennaiPlaces.SHOLINGANALLUR,
                new Auto("TN-09-CD-1009", "TVS King")
        ), startTime, true);

        // CAB ECONOMY captains: Ajith is nearest to T. Nagar / Egmore but prefers short trips (<= 5 km)
        Captain shortTripCaptain = new Captain(
                "Ajith", "+91 98401 23106",
                ChennaiPlaces.EGMORE,
                new CabEconomy("TN-09-EF-1006", "Hyundai Aura"),
                5.0
        );
        addCaptain(shortTripCaptain, startTime, true);

        addCaptain(new Captain(
                "Vijay", "+91 98401 23105",
                ChennaiPlaces.CHENNAI_CENTRAL,
                new CabEconomy("TN-09-EF-1005", "Swift Dzire")
        ), startTime, true);

        // CAB PREMIUM captains
        addCaptain(new Captain(
                "Kumar", "+91 98401 23107",
                ChennaiPlaces.CHENNAI_AIRPORT,
                new CabPremium("TN-09-GH-1007", "Toyota Innova")
        ), startTime, true);

        // Intentionally remains KYC_PENDING
        Captain pendingCaptain = new Captain(
                "Senthil", "+91 98401 23108",
                ChennaiPlaces.TAMBARAM,
                new CabPremium("TN-09-GH-1008", "Kia Carens")
        );
        captainService.registerCaptain(pendingCaptain);
    }

    private void addCaptain(Captain captain, LocalDateTime startTime, boolean verifyKyc)
            throws RideHailingException {
        if (verifyKyc) {
            captain.verifyKyc();
            captain.goOnline(captain.getLocation(), startTime);
        }
        captainService.registerCaptain(captain);
    }

    public List<Customer> getCustomers() {
        return customerService.getAllCustomers();
    }

    public List<Captain> getCaptains() {
        return captainService.getAllCaptains();
    }

    public Customer getCustomer(int index) {
        return customerService.getAllCustomers().get(index);
    }

    public Captain getCaptain(int index) {
        return captainService.getAllCaptains().get(index);
    }

    public CustomerService getCustomerService() {
        return customerService;
    }

    public CaptainService getCaptainService() {
        return captainService;
    }

    public void printWorld() {
        System.out.println("\n========== CHENNAI WORLD ==========");

        System.out.println("\nCUSTOMERS:");
        for (Customer customer : getCustomers()) {
            System.out.println(
                    customer.getId() + " | "
                            + customer.getName() + " | Location: "
                            + customer.getLocation().getName()
                            + " | Wallet: " + customer.getWalletBalance()
            );
        }

        System.out.println("\nCAPTAINS:");
        for (Captain captain : getCaptains()) {
            System.out.println(
                    captain.getId() + " | "
                            + captain.getName() + " | "
                            + captain.getVehicle().getType() + " | "
                            + captain.getLocation().getName() + " | "
                            + captain.getStatus()
                            + (captain.getMaxPreferredTripKm() < 60
                                ? " | MaxTrip: " + captain.getMaxPreferredTripKm() + " km" : "")
                            + (!captain.getDuesOwed().isZero()
                                ? " | Dues: " + captain.getDuesOwed() : "")
            );
        }

        System.out.println("===================================\n");
    }
}
