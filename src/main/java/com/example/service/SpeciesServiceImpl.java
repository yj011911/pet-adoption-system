package com.example.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.mapper.SpeciesMapper;
import com.example.model.Species;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SpeciesServiceImpl implements SpeciesService {

    @Autowired
    private SpeciesMapper speciesMapper;

    @Override
    @Cacheable(value = "species", unless = "#result.isEmpty()")
    public List<Species> listAll() {
        LambdaQueryWrapper<Species> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(Species::getSortOrder);
        return speciesMapper.selectList(wrapper);
    }

    @Override
    public Species getById(Integer id) {
        return speciesMapper.selectById(id);
    }

    @Override
    @CacheEvict(value = "species", allEntries = true)
    public void add(Species species) {
        speciesMapper.insert(species);
    }

    @Override
    @CacheEvict(value = "species", allEntries = true)
    public void update(Species species) {
        speciesMapper.updateById(species);
    }

    @Override
    @CacheEvict(value = "species", allEntries = true)
    public void delete(Integer id) {
        speciesMapper.deleteById(id);
    }
}
