package com.rupambiswas.redis_demo.service;

import com.rupambiswas.redis_demo.entity.Book;
import com.rupambiswas.redis_demo.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
//    private final RedisService redisService;

    @Cacheable(value = "allBooks")
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

//    public Book getBookById(Long id) {
//
//        String key = "book:" + id;
//
//        Object cahcedBook = redisService.get(key);
//
//        if(cahcedBook != null) {
//            System.out.println("CACHE HIT");
//            return (Book) cahcedBook;
//        }
//
//        System.out.println("CACHE MISS");
//
//        Book book = bookRepository.findById(id)
//                .orElseThrow(() -> new RuntimeException("Book not found"));
//
////        redisService.set(key, book);
//
//        redisService.set(key, book, 5, TimeUnit.MINUTES);
//
//        return book;
//    }

    @Cacheable(value = "books", key = "#id")
    public Book getBookById(Long id) {

        System.out.println("DATABASE HIT");

        return bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found"));
    }

    @CacheEvict(value = "allBooks", allEntries = true)
    public Book createBook(Book book) {
        return bookRepository.save(book);
    }

//    public Book updateBook(Long id, Book updatedBook) {
//
//        Book existingBook = bookRepository.findById(id)
//                .orElseThrow(() -> new RuntimeException("Book not found"));
//
//        existingBook.setTitle(updatedBook.getTitle());
//        existingBook.setPrice(updatedBook.getPrice());
//
//        Book savedBook = bookRepository.save(existingBook);
//
//        String key = "book:" + id;
//
//        redisService.delete(key);
//
//        return savedBook;
//    }

//    @CacheEvict(value = "books", key = "#id")
//    @CachePut(value = "books", key = "#id")
    @Caching(
            put = @CachePut(value = "books", key = "#id"),
            evict = @CacheEvict(value = "allBooks", allEntries = true)
    )
    public Book updateBook(Long id, Book updatedBook) {

        Book existingBook = bookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found"));

        existingBook.setTitle(updatedBook.getTitle());
        existingBook.setPrice(updatedBook.getPrice());

        return bookRepository.save(existingBook);
    }

//    public void deleteBook(Long id) {
//
//        bookRepository.deleteById(id);
//
//        String key = "book:" + id;
//
//        redisService.delete(key);
//    }

//    @CacheEvict(value = "books", key = "#id")
    @Caching(
            evict = {
                    @CacheEvict(value = "books", key = "#id"),
                    @CacheEvict(value = "allBooks", allEntries = true)
            }
    )
    public void deleteBook(Long id) {

        bookRepository.deleteById(id);
    }
}