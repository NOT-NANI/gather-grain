package com.example.foodorder.repository;

import com.example.foodorder.domain.*;
import java.util.*;

public interface MenuRepository {
  Optional<MenuItem> findById(int id);

  List<MenuItem> findAll();
}
