package com.example.validacionfacial;

import java.security.GeneralSecurityException;

public interface Cifrador {

    byte[] cifrar(byte[] datos) throws GeneralSecurityException;

    byte[] descifrar(byte[] datosCifrados) throws GeneralSecurityException;
}
