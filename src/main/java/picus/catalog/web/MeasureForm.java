package picus.catalog.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MeasureForm {

    @NotBlank
    @Size(max = 150)
    private String name = "";

    @NotNull
    @Size(max = 1000)
    private String description = "";

    @NotBlank
    @Size(max = 80)
    private String typology = "";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTypology() {
        return typology;
    }

    public void setTypology(String typology) {
        this.typology = typology;
    }
}
