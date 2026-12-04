package ru.itmo.airlines.core.dao.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import ru.itmo.airlines.core.dao.entity.RunSettingsEntity;

import java.util.UUID;

public interface RunSettingsRepository
    extends JpaRepository<RunSettingsEntity, UUID> {

    @Modifying
    @Query(value = """
        insert into run_settings (run_id, simulation, timing, flight, pricing, overbooking, costs)
        select :target, simulation, timing, flight, pricing, overbooking, costs
        from run_settings where run_id = :source
        """, nativeQuery = true)
    int copySettings(UUID source, UUID target);
}
