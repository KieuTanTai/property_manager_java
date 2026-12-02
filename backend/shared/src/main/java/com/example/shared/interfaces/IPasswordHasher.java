package com.example.shared.interfaces;

public interface IPasswordHasher<T> {

    String hash(T account, String password);

    boolean verify(T account, String password, String hash);
}
