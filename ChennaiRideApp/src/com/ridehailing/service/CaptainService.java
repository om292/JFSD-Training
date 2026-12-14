
package com.ridehailing.service;

import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.CaptainStatus;
import com.ridehailing.model.vehicle.VehicleType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CaptainService {

    private final List<Captain> captains = new ArrayList<>();

    public void registerCaptain(Captain captain) {
        if (captain == null) {
            throw new IllegalArgumentException("Captain cannot be null");
        }

        if (captains.contains(captain)) {
            throw new IllegalArgumentException("Captain already registered");
        }

        captains.add(captain);
    }

    public List<Captain> getAllCaptains() {
        return Collections.unmodifiableList(captains);
    }

    public Captain findById(String id) {
        for (Captain captain : captains) {
            if (captain.getId().equals(id)) {
                return captain;
            }
        }
        return null;
    }

    public List<Captain> getAvailableCaptains() {
        List<Captain> available = new ArrayList<>();

        for (Captain captain : captains) {
            if (captain.getStatus() == CaptainStatus.AVAILABLE) {
                available.add(captain);
            }
        }

        return Collections.unmodifiableList(available);
    }

    public List<Captain> getAvailableCaptains(VehicleType vehicleType) {
        List<Captain> available = new ArrayList<>();

        for (Captain captain : captains) {
            if (captain.getStatus() == CaptainStatus.AVAILABLE
                    && captain.getVehicle().getType() == vehicleType) {
                available.add(captain);
            }
        }

        return Collections.unmodifiableList(available);
    }

    public int getTotalCaptains() {
        return captains.size();
    }

    public long getAvailableCaptainCount() {
        return captains.stream()
                .filter(c -> c.getStatus() == CaptainStatus.AVAILABLE)
                .count();
    }
}
