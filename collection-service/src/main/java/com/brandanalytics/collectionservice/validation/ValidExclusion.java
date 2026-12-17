package com.brandanalytics.collectionservice.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = ExclusionValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidExclusion {

    String message() default "Invalid exclusion";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

