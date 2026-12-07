package com.example.aula4.Model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("SECRETARIA")
public class Secretaria extends PessoaFisica {
}
