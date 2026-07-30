package com.dylanhsu.warehouse.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dylanhsu.warehouse.entity.LocationEntity;
import com.dylanhsu.warehouse.entity.ZoneEntity;
import com.dylanhsu.warehouse.repository.LocationRepository;
import com.dylanhsu.warehouse.repository.ZoneRepository;
import com.dylanhsu.warehouse.web.dto.ZoneDtos.ZoneRequest;
import com.dylanhsu.warehouse.web.dto.ZoneDtos.ZoneResponse;

/**
 * 庫區維護。
 *
 * 庫區跟庫位是「一改全改」的關係：
 * 新增庫區時自動展開整片庫位；修改尺寸/溫層會重建該庫區的庫位
 * （裡面的庫存會清空——就像現實中改建貨架前要先清架）；刪除同理。
 */
@Service
public class ZoneService {

    private final ZoneRepository zoneRepository;
    private final LocationRepository locationRepository;

    public ZoneService(ZoneRepository zoneRepository, LocationRepository locationRepository) {
        this.zoneRepository = zoneRepository;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> list() {
        return zoneRepository.findAllByOrderByCodeAsc().stream().map(ZoneResponse::from).toList();
    }

    @Transactional
    public ZoneResponse create(ZoneRequest request) {
        if (zoneRepository.existsByCode(request.code())) {
            throw new IllegalArgumentException("庫區代碼已存在：" + request.code());
        }
        ZoneEntity zone = new ZoneEntity(
                request.code(), request.name(), request.temperature(),
                request.rows(), request.cols(), request.levels(),
                request.originX(), request.originZ());
        zone.setPhoto(request.photo());
        zone = zoneRepository.save(zone);
        locationRepository.saveAll(expandLocations(zone));
        return ZoneResponse.from(zone);
    }

    @Transactional
    public ZoneResponse update(Long id, ZoneRequest request) {
        ZoneEntity zone = zoneRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("查無庫區 id=" + id));
        if (!zone.getCode().equals(request.code()) && zoneRepository.existsByCode(request.code())) {
            throw new IllegalArgumentException("庫區代碼已存在：" + request.code());
        }

        // 尺寸、溫層或代碼變了，庫位編號跟格數都不再成立，整片重建（庫存清空）
        boolean rebuildLocations = zone.getRows() != request.rows()
                || zone.getCols() != request.cols()
                || zone.getLevels() != request.levels()
                || zone.getTemperature() != request.temperature()
                || !zone.getCode().equals(request.code());

        zone.setCode(request.code());
        zone.setName(request.name());
        zone.setTemperature(request.temperature());
        zone.setRows(request.rows());
        zone.setCols(request.cols());
        zone.setLevels(request.levels());
        zone.setOriginX(request.originX());
        zone.setOriginZ(request.originZ());
        zone.setPhoto(request.photo());

        if (rebuildLocations) {
            locationRepository.deleteByZoneId(zone.getId());
            locationRepository.flush();
            locationRepository.saveAll(expandLocations(zone));
        }
        return ZoneResponse.from(zone);
    }

    @Transactional
    public void delete(Long id) {
        ZoneEntity zone = zoneRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("查無庫區 id=" + id));
        locationRepository.deleteByZoneId(zone.getId());
        zoneRepository.delete(zone);
    }

    /** 把庫區展開成 rows × cols × levels 個空庫位 */
    private List<LocationEntity> expandLocations(ZoneEntity zone) {
        List<LocationEntity> locations = new ArrayList<>();
        for (int row = 1; row <= zone.getRows(); row++) {
            for (int col = 1; col <= zone.getCols(); col++) {
                for (int level = 1; level <= zone.getLevels(); level++) {
                    locations.add(new LocationEntity(
                            "%s-%02d-%02d-%d".formatted(zone.getCode(), row, col, level),
                            zone, row, col, level));
                }
            }
        }
        return locations;
    }
}
