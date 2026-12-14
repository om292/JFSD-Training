# Chennai Ride App — Core Java 17 OOPs Engine

Plain Core Java 17 ride-hailing engine simulating one working day in Chennai across **Bike**, **Auto**, **CabEconomy**, and **CabPremium** rides, with no external libraries, no Spring, and no database.

---

## How to Compile and Run

### macOS / Linux
```bash
cd ChennaiRideApp
chmod +x build.sh
./build.sh
```
Or manually:
```bash
cd ChennaiRideApp
mkdir -p out
javac --release 17 -d out $(find src -name "*.java")
java -cp out com.ridehailing.app.ChennaiRideApp
java -cp out com.ridehailing.check.SelfCheck
```

### Windows
```bat
cd ChennaiRideApp
build.bat
```

### Bonus: Interactive Console Menu
Run with `--menu` to launch the Customer App, Captain App, Operations Dashboard, and Clock Menu:
```bash
java -cp out com.ridehailing.app.ChennaiRideApp --menu
```

---

## OOPs Concepts Map (Section 1.3)

| OOPs Concept | Where Used (Class + Method / Member) |
|---|---|
| **Encapsulation** | All fields `private` across every domain class; `Ride` exposes no `setStatus()` — status changes only through `assignCaptain()`, `markArrived()`, `start()`, `reachDestination()`, `endEarly()`, `markPaymentPending()`, `complete()`, `cancel()`, `returnToMatching()`. `Customer.getRideHistory()` and `Ride.getTimeline()` return unmodifiable views. |
| **Abstraction (abstract class)** | `User` (`getRole()`), `Vehicle` (`getType()`, `baseFare()`, `perKmRate()`, `perMinuteRate()`, `minimumFare()`, `seatCapacity()`, `averageSpeedKmph()`, `peakSpeedKmph()`), and `Cab` (`luggageCapacity()`). |
| **Abstraction (interface)** | `Payable` (`pay()`, `method()`, `status()`, `resultMessage()`) and `Notifier` (`notify()`, default `handles()`). |
| **Hierarchical inheritance** | `User → Customer / Captain`; `Vehicle → Bike / Auto / Cab`. |
| **Multilevel inheritance** | `Vehicle → Cab → CabEconomy / CabPremium` (`CabPremium` overrides `averageSpeedKmph()`). |
| **Runtime polymorphism** | `Vehicle.calculateBaseFare(distanceKm, minutes)` (`final`) computes fare once using overridden `baseFare()`, `perKmRate()`, `perMinuteRate()`, `minimumFare()` across `Bike`, `Auto`, `CabEconomy`, `CabPremium`. |
| **Dynamic dispatch** | `PaymentService.processPayment(Payable, Money)` invokes `payment.pay(amount)` without checking the concrete implementation; `RideService.publish(...)` dispatches across `List<Notifier>` (`PushNotifier`, `SmsNotifier`, `WhatsAppNotifier`) without `instanceof`. |
| **Method overloading** | Overloaded constructors chained with `this(...)` in `Captain` (3 constructors) and `Vehicle`/`Bike`/`Auto`/`CabEconomy`/`CabPremium` (2 constructors); overloaded `RideService.bookRide(...)` (3 versions) and `FareService.generateReceipt(...)` (2 versions); overloaded `Captain.settleDues()` / `settleDues(Money)`. |
| **Composition** | `Captain` **has-a** `private final Vehicle vehicle` (required, set once in constructor). |
| **Aggregation** | `Ride` and `RideRequest` hold references to existing `Customer` and `Captain` objects; `OutstandingFee` references the compensated `Captain`. |
| **Immutability / value object** | `Money` (`final` class, private constructor, `BigDecimal` scale 2 `HALF_UP`), `Location` (`final`), `FareReceipt` (`final`, computes subtotal/GST/total in constructor), `FareEstimate`, `RideRequest`, `TimelineEntry`, `OutstandingFee`. |
| **Enums with fields & methods** | `VehicleType` (`seats`, `lateCancelFee`, `noShowFee`, `canCarry()`), `RideStatus` (`label`, `active`, `canBeCancelled()`), `CaptainStatus` (`canReceiveOffers()`), `CancellationReason` (nested `Party`, `canBeUsedBy()`), `PaymentMethod`, `PaymentStatus`, `RideEvent`. |
| **`static` members** | `Customer.nextId`, `Captain.nextId`, `Ride.nextId`, `Money.ZERO`, `Money.of(...)` factories, `ChennaiPlaces.*`, `FareService.GST_PERCENT`, `EarningsService.COMMISSION_PERCENT`. |
| **`final` keyword** | `final` classes (`Money`, `Location`, `ServiceArea`, `ChennaiPlaces`, `Bike`, `Auto`, `CabEconomy`, `CabPremium`, `FareReceipt`, `OutstandingFee`), `final` methods (`Vehicle.calculateBaseFare()`, `Vehicle.travelMinutes()`, `User.moveTo()`, `User.equals()`, `Ride.equals()`), and `private final` fields. |
| **`equals()` / `hashCode()` / `toString()`** | Entity equality by `id` (`User`, `Ride`, registration number on `Vehicle`); value equality (`Money`, `Location`); formatted `toString()` (`Money` as `₹1,234.50`, `FareReceipt`, `Ride`, `DayEarnings`). |
| **Custom exceptions** | Checked `RideHailingException` hierarchy (`InvalidBookingException`, `OutOfServiceAreaException`, `ActiveRideExistsException`, `PaymentPendingException`, `NoCaptainAvailableException`, `CaptainNotEligibleException`, `CaptainBusyException`, `InvalidRideStatusException`, `InvalidOtpException`, `InsufficientWalletBalanceException`). |

---

## Checked vs. Unchecked Exceptions Design Decision

- **Checked exceptions (`RideHailingException` and subclasses):** Used for **recoverable business and workflow outcomes** that callers must explicitly handle and present cleanly without crashing (e.g., `OutOfServiceAreaException`, `ActiveRideExistsException`, `PaymentPendingException`, `NoCaptainAvailableException`, `InvalidOtpException` carrying `attemptsLeft`, `InsufficientWalletBalanceException` carrying `balance` and `required`).
- **Unchecked exceptions (`IllegalArgumentException`, `IllegalStateException`, `UnsupportedOperationException`):** Used for **programming / contract violations** (e.g., negative `Money` math, non-TN vehicle plates, moving `SimulatedClock` backwards, wrong customer requesting OTP, re-using a `Payable`, modifying unmodifiable history lists).

---

## Class Diagram (Bonus)

```mermaid
classDiagram
    class User {
        <<abstract>>
        -String id
        -String name
        -String phone
        -Location location
        +getRole()* String
        #moveTo(Location) void
    }
    class Customer {
        -Money walletBalance
        -List~OutstandingFee~ outstandingFeeItems
        +topUpWallet(Money) void
        +debitWallet(Money) void
    }
    class Captain {
        -Vehicle vehicle
        -CaptainStatus status
        -Money duesOwed
        +verifyKyc() void
        +goOnline(Location, LocalDateTime) void
        +settleDues() void
    }
    User <|-- Customer
    User <|-- Captain

    class Vehicle {
        <<abstract>>
        -String registrationNumber
        +calculateBaseFare(double, long) Money
        +travelMinutes(double, boolean, boolean) long
    }
    class Bike
    class Auto
    class Cab {
        <<abstract>>
        +luggageCapacity()* int
    }
    class CabEconomy
    class CabPremium
    Vehicle <|-- Bike
    Vehicle <|-- Auto
    Vehicle <|-- Cab
    Cab <|-- CabEconomy
    Cab <|-- CabPremium
    Captain *-- Vehicle : has-a

    class Ride {
        -String id
        -RideRequest request
        -RideStatus status
        -FareReceipt receipt
        +assignCaptain(...) void
        +start(...) void
        +complete(...) void
        +cancel(...) void
    }
    Ride o-- Customer
    Ride o-- Captain

    class Payable {
        <<interface>>
        +pay(Money) PaymentStatus
    }
    class UpiPayment
    class CashPayment
    class WalletPayment
    Payable <|.. UpiPayment
    Payable <|.. CashPayment
    Payable <|.. WalletPayment

    class Notifier {
        <<interface>>
        +notify(User, RideEvent, String) void
    }
    Notifier <|.. PushNotifier
    Notifier <|.. SmsNotifier
    Notifier <|.. WhatsAppNotifier
```
