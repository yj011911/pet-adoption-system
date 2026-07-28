package com.example.service;

import com.example.model.Species;
import java.util.List;

public interface SpeciesService {
    List<Species> listAll();
    Species getById(Integer id);
    void add(Species species);
    void update(Species species);
    void delete(Integer id);
}
