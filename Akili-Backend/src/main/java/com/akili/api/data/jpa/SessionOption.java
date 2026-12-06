package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Embeddable
@NoArgsConstructor
@AllArgsConstructor
public class SessionOption {

    @Column(name = "option_key", nullable = false, length = 10)
    private String key;

    @Column(name = "text", nullable = false, length = 500)
    private String text;
}
