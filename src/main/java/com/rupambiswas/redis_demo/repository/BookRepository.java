package com.rupambiswas.redis_demo.repository;

import com.rupambiswas.redis_demo.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {
}