package br.com.littlesummit.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Insumo retornado por /api/materials.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Material {
    private Long id;
    private String name;
    private String unit;
    private BigDecimal currentQuantity;
    private BigDecimal minimumQuantity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getCurrentQuantity() { return currentQuantity; }
    public void setCurrentQuantity(BigDecimal currentQuantity) { this.currentQuantity = currentQuantity; }
    public BigDecimal getMinimumQuantity() { return minimumQuantity; }
    public void setMinimumQuantity(BigDecimal minimumQuantity) { this.minimumQuantity = minimumQuantity; }

    @JsonIgnore
    public boolean isLowStock() {
        return currentQuantity != null && minimumQuantity != null
                && currentQuantity.compareTo(minimumQuantity) <= 0;
    }

    @Override
    public String toString() {
        return name;
    }
}
