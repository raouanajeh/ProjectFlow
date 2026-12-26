package tn.essat.projectflow.dto.user;

import tn.essat.projectflow.entity.Role;

/** Données nécessaires à la création d'un compte (inscription publique ou création par l'administrateur). */
public record NewAccount(String firstName, String lastName, String email, String password, String jobTitle,
                         Role role) {
}
