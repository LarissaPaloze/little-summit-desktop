package br.com.littlesummit.desktop.model;

import java.math.BigDecimal;

/**
 * Linha da receita em edição na tela de Produtos (insumo + quantidade por unidade).
 */
public class RecipeItem {
    private final Long materialId;
    private final String materialName;
    private final String unit;
    private final BigDecimal quantityPerUnit;

    public RecipeItem(Long materialId, String materialName, String unit, BigDecimal quantityPerUnit) {
        this.materialId = materialId;
        this.materialName = materialName;
        this.unit = unit;
        this.quantityPerUnit = quantityPerUnit;
    }

    public Long getMaterialId() { return materialId; }
    public String getMaterialName() { return materialName; }
    public String getUnit() { return unit; }
    public BigDecimal getQuantityPerUnit() { return quantityPerUnit; }
}
