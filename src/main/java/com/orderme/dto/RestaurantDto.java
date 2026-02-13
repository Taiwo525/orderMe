package com.orderme.dto;

import com.orderme.model.ContactInformation;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class RestaurantDto {
    private Long id;
    
    @NotBlank(message = "Restaurant title is required")
    private String title;
    
    private List<String> images;
    private String description;
    private ContactInformation contactInformation;
}
