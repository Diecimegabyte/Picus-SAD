package picus.reporting.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import picus.reporting.application.OperatorQuarterlySheetView;
import picus.reporting.application.SaveOperatorQuarterlySheetCommand;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;
import picus.reporting.domain.ServiceNetworkNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
@Setter
public class OperatorQuarterlySheetForm {

    @NotBlank(message = "Il trimestre è obbligatorio")
    private String quarterCode;

    private String quarter;

    private String firstName;
    private String lastName;
    private String birthPlace;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthDate;

    private String taxCode;
    private String operatorType;
    private String contractType;
    private String contractLevel;

    @Min(value = 0, message = "Il costo orario lordo deve essere un numero valido")
    private BigDecimal hourlyGrossCost;

    @Min(value = 0, message = "Le ore lavorate devono essere un numero valido")
    private BigDecimal hoursWorked;

    @Min(value = 0, message = "Il valore deve essere compreso tra 0 e 1000000")
    @Max(value = 1000000, message = "Il valore deve essere compreso tra 0 e 1000000")
    private Integer assistedHouseholdsCount;

    @Min(value = 0, message = "Il valore deve essere compreso tra 0 e 1000000")
    @Max(value = 1000000, message = "Il valore deve essere compreso tra 0 e 1000000")
    private Integer totalBeneficiariesCount;

    @Min(value = 0, message = "Il valore deve essere compreso tra 0 e 1000000")
    @Max(value = 1000000, message = "Il valore deve essere compreso tra 0 e 1000000")
    private Integer directAccessCount;

    private Map<String, @Min(value = 0, message = "Il conteggio deve essere compreso tra 0 e 1000000") @Max(value = 1000000, message = "Il conteggio deve essere compreso tra 0 e 1000000") Integer> categoryEntries = new HashMap<>();

    private Set<String> networkNodes = new LinkedHashSet<>();
    private String serviceNetworkNotes;
    private boolean signatureAccepted;
    private String signatureName;

    public void setQuarter(String q) {
        this.quarter = q;
        if (q != null && !q.isBlank()) { this.quarterCode = q; }
    }

    public String getQuarter() {
        return this.quarter != null ? this.quarter : this.quarterCode;
    }

    public void setQuarterCode(String q) {
        this.quarterCode = q;
        if (q != null && !q.isBlank()) { this.quarter = q; }
    }

    public String getQuarterCode() {
        return this.quarterCode != null ? this.quarterCode : this.quarter;
    }

    public String getEmploymentType() { return operatorType; }
    public void setEmploymentType(String employmentType) { this.operatorType = employmentType; }


    public String quarterCode() { return getQuarterCode(); }
    public String quarter() { return getQuarter(); }
    public String firstName() { return firstName; }
    public String lastName() { return lastName; }
    public String birthPlace() { return birthPlace; }
    public LocalDate birthDate() { return birthDate; }
    public String taxCode() { return taxCode; }
    public String operatorType() { return operatorType; }
    public String employmentType() { return operatorType; }
    public String contractType() { return contractType; }
    public String contractLevel() { return contractLevel; }
    public BigDecimal hourlyGrossCost() { return hourlyGrossCost; }
    public BigDecimal hoursWorked() { return hoursWorked; }
    public Integer assistedHouseholdsCount() { return assistedHouseholdsCount; }
    public Integer totalBeneficiariesCount() { return totalBeneficiariesCount; }
    public Integer directAccessCount() { return directAccessCount; }
    public Map<String, Integer> categoryEntries() { return categoryEntries; }
    public Set<String> networkNodes() { return networkNodes; }
    public String serviceNetworkNotes() { return serviceNetworkNotes; }
    public boolean signatureAccepted() { return signatureAccepted; }
    public String signatureName() { return signatureName; }

    public Integer categoryValue(SectionOneCategory category) {
        return category == null ? null : categoryEntries.get(category.name());
    }

    public boolean hasNetworkNode(ServiceNetworkNode node) {
        return node != null && networkNodes != null && networkNodes.contains(node.name());
    }


    public void setCount_DONNE(Integer v) { if (v != null) categoryEntries.put("DONNE", v); }
    public void setCount_UOMINI(Integer v) { if (v != null) categoryEntries.put("UOMINI", v); }
    public void setCount_MINORI(Integer v) { if (v != null) categoryEntries.put("MINORI", v); }
    public void setCount_ANZIANI(Integer v) { if (v != null) categoryEntries.put("ANZIANI", v); }
    public void setCount_DISABILI(Integer v) { if (v != null) categoryEntries.put("DISABILI", v); }
    public void setCount_STRANIERI(Integer v) { if (v != null) categoryEntries.put("STRANIERI", v); }
    public void setCount_SENZA_DIMORA(Integer v) { if (v != null) categoryEntries.put("SENZA_DIMORA", v); }
    public void setCount_ACCOMPAGNATI_AI_SERVIZI(Integer v) { if (v != null) categoryEntries.put("ACCOMPAGNATI_AI_SERVIZI", v); }

    public Integer getCount_DONNE() { return categoryEntries.get("DONNE"); }
    public Integer getCount_UOMINI() { return categoryEntries.get("UOMINI"); }
    public Integer getCount_MINORI() { return categoryEntries.get("MINORI"); }
    public Integer getCount_ANZIANI() { return categoryEntries.get("ANZIANI"); }
    public Integer getCount_DISABILI() { return categoryEntries.get("DISABILI"); }
    public Integer getCount_STRANIERI() { return categoryEntries.get("STRANIERI"); }
    public Integer getCount_SENZA_DIMORA() { return categoryEntries.get("SENZA_DIMORA"); }
    public Integer getCount_ACCOMPAGNATI_AI_SERVIZI() { return categoryEntries.get("ACCOMPAGNATI_AI_SERVIZI"); }

    public static OperatorQuarterlySheetForm fromView(OperatorQuarterlySheetView view) {
        OperatorQuarterlySheetForm form = new OperatorQuarterlySheetForm();
        form.setQuarterCode(view.quarterCode());
        if (view.content() != null) {
            OperatorSheetContent content = view.content();
            form.setFirstName(content.firstName());
            form.setLastName(content.lastName());
            form.setBirthPlace(content.birthPlace());
            form.setBirthDate(content.birthDate());
            form.setTaxCode(content.taxCode());

            form.setOperatorType(content.operatorType() != null ? content.operatorType().name() : null);

            form.setContractType(content.contractType());
            form.setContractLevel(content.contractLevel());
            form.setHourlyGrossCost(content.hourlyGrossCost());
            form.setHoursWorked(content.hoursWorked());
            form.setAssistedHouseholdsCount(content.assistedHouseholdsCount());
            form.setTotalBeneficiariesCount(content.totalBeneficiariesCount());
            form.setDirectAccessCount(content.directAccessCount());

            if (content.categoryCounts() != null) {
                Map<String, Integer> map = new HashMap<>();
                content.categoryCounts().forEach((cat, count) -> {
                    if (cat != null && count != null) {
                        map.put(cat.name(), count);
                    }
                });
                form.setCategoryEntries(map);
            }

            if (content.networkNodes() != null) {
                Set<String> nodes = content.networkNodes().stream()
                        .map(ServiceNetworkNode::name)
                        .collect(Collectors.toCollection(LinkedHashSet::new));
                form.setNetworkNodes(nodes);
            }

            form.setServiceNetworkNotes(content.serviceNetworkNotes());
            form.setSignatureAccepted(content.signatureAccepted());
            form.setSignatureName(content.signatureName());
        }
        return form;
    }

    public SaveOperatorQuarterlySheetCommand toCommand() {
        String code = (this.quarterCode != null && !this.quarterCode.isBlank()) ? this.quarterCode : getQuarter();
        ReportingQuarter quarter = ReportingQuarter.parse(code);

        OperatorEmploymentType empType;
        try {
            empType = (this.operatorType != null && !this.operatorType.isBlank())
                    ? OperatorEmploymentType.valueOf(this.operatorType)
                    : null;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Tipologia di operatore non valida.");
        }

        Map<SectionOneCategory, Integer> categoryCounts = new EnumMap<>(SectionOneCategory.class);
        if (this.categoryEntries != null) {
            this.categoryEntries.forEach((key, val) -> {
                if (key != null && !key.isBlank() && val != null) {
                    categoryCounts.put(SectionOneCategory.valueOf(key), val);
                }
            });
        }

        Set<ServiceNetworkNode> networkNodesEnum;
        try {
            networkNodesEnum = (this.networkNodes != null && !this.networkNodes.isEmpty())
                    ? this.networkNodes.stream()
                    .filter(node -> node != null && !node.isBlank())
                    .map(ServiceNetworkNode::valueOf)
                    .collect(Collectors.toSet())
                    : Set.of();
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Nodo della rete dei servizi non valido.");
        }

        OperatorSheetContent content = new OperatorSheetContent(
                this.firstName,
                this.lastName,
                this.birthPlace,
                this.birthDate,
                this.taxCode,
                empType,
                this.contractType,
                this.contractLevel,
                this.hourlyGrossCost,
                this.hoursWorked,
                this.assistedHouseholdsCount,
                this.totalBeneficiariesCount,
                this.directAccessCount,
                categoryCounts,
                networkNodesEnum,
                this.serviceNetworkNotes,
                this.signatureAccepted,
                this.signatureName
        );
        return new SaveOperatorQuarterlySheetCommand(quarter, content);
    }
}