package com.paylink.billercatalog.api;
import com.paylink.billercatalog.application.BillerCatalogService; import jakarta.validation.Valid; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*; import java.math.BigDecimal; import java.util.*;
@RestController @RequestMapping("/api/billers") public class BillerCatalogController {
 private final BillerCatalogService service; public BillerCatalogController(BillerCatalogService service){this.service=service;}
 public record BillerRequest(@NotBlank String name,@NotBlank String type,@NotBlank String protocol){}
 public record ServiceRequest(@NotBlank String name,@NotNull BigDecimal minAmount,@NotNull BigDecimal maxAmount){}
 @GetMapping public List<Map<String,Object>> list(){return service.listBillers();}
 @GetMapping("/{id}") public Map<String,Object> get(@PathVariable long id){return service.getBiller(id);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Map<String,Long> create(@Valid @RequestBody BillerRequest r){return Map.of("id",service.createBiller(r.name(),r.type(),r.protocol()));}
 @PutMapping("/{id}") public Map<String,String> update(@PathVariable long id,@Valid @RequestBody BillerRequest r){service.updateBiller(id,r.name(),r.type(),r.protocol());return Map.of("status","UPDATED");}
 @PatchMapping("/{id}/active") public Map<String,String> active(@PathVariable long id,@RequestParam boolean active){service.setBillerActive(id,active);return Map.of("status",active?"ACTIVE":"DISABLED");}
 @GetMapping("/{id}/services") public List<Map<String,Object>> services(@PathVariable long id){return service.listServices(id);}
 @PostMapping("/{id}/services") @ResponseStatus(HttpStatus.CREATED) public Map<String,Long> addService(@PathVariable long id,@Valid @RequestBody ServiceRequest r){return Map.of("id",service.createService(id,r.name(),r.minAmount(),r.maxAmount()));}
 @GetMapping("/services/{serviceId}") public Map<String,Object> getService(@PathVariable long serviceId){return service.getService(serviceId);}
 @PutMapping("/services/{serviceId}") public Map<String,String> updateService(@PathVariable long serviceId,@Valid @RequestBody ServiceRequest r){service.updateService(serviceId,r.name(),r.minAmount(),r.maxAmount());return Map.of("status","UPDATED");}
 @PatchMapping("/services/{serviceId}/active") public Map<String,String> serviceActive(@PathVariable long serviceId,@RequestParam boolean active){service.setServiceActive(serviceId,active);return Map.of("status",active?"ACTIVE":"DISABLED");}
}
