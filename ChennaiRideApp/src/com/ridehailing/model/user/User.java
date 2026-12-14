
package com.ridehailing.model.user;

import com.ridehailing.model.common.Location;
import java.util.Objects;

public abstract class User {

    private final String id;
    private final String name;
    private final String phone;
    private Location location;

    private int ratingCount;
    private int ratingTotal;

    public User(String id, String name, String phone, Location location) {

        if (id == null || id.isBlank())
            throw new IllegalArgumentException("Invalid ID");

        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Name cannot be empty");

        if (phone == null ||
            !phone.matches("\\+91\\s\\d{5}\\s\\d{5}")) {
            throw new IllegalArgumentException("Invalid phone number");
        }

        this.id = id;
        this.name = name;
        this.phone = phone;
        this.location = Objects.requireNonNull(location);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public Location getLocation() {
        return location;
    }

    public abstract String getRole();

    protected final void moveTo(Location location) {
        this.location = Objects.requireNonNull(location);
    }

    public void receiveRating(int stars) {
        if (stars < 1 || stars > 5)
            throw new IllegalArgumentException(
                "Rating must be between 1 and 5"
            );

        ratingTotal += stars;
        ratingCount++;
    }

    public double getAverageRating() {
        if (ratingCount == 0) return 0.0;
        return (double) ratingTotal / ratingCount;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    @Override
    public final boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof User)) return false;
        User other = (User) obj;
        return id.equals(other.id);
    }

    @Override
    public final int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return getRole() + "{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", phone='" + phone + '\'' +
                ", location=" + location +
                '}';
    }
}
