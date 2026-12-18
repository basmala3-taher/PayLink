package com.paylink.billercatalog.application;
import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.math.BigDecimal; import java.util.*;
@Service public class BillerCatalogService {
 private final JdbcTemplate jdbc; public BillerCatalogService(JdbcTemplate jdbc){this.jdbc=jdbc;}
 public List<Map<String,Object>> listBillers(){return jdbc.queryForList("SELECT BillerID,Name,Type,Protocol,Active FROM Biller WHERE Active=1 ORDER BY Name");}
 public Map<String,Object> getBiller(long id){return jdbc.queryForMap("SELECT BillerID,Name,Type,Protocol,Active FROM Biller WHERE BillerID=?",id);}
 @Transactional public long createBiller(String name,String type,String protocol){if(name==null||name.isBlank())throw new IllegalArgumentException("Biller name is required");long id=jdbc.queryForObject("INSERT INTO Biller(Name,Type,Protocol,Active) VALUES(?,?,?,1); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)",Long.class,name,type,protocol);audit("BILLER_CREATED", "Biller "+id+" created");return id;}
 @Transactional public void updateBiller(long id,String name,String type,String protocol){int n=jdbc.update("UPDATE Biller SET Name=?,Type=?,Protocol=? WHERE BillerID=?",name,type,protocol,id);if(n==0)throw new IllegalArgumentException("Biller not found");audit("BILLER_UPDATED","Biller "+id+" updated");}
 @Transactional public void setBillerActive(long id,boolean active){if(jdbc.update("UPDATE Biller SET Active=? WHERE BillerID=?",active,id)==0)throw new IllegalArgumentException("Biller not found");audit(active?"BILLER_ENABLED":"BILLER_DISABLED","Biller "+id);}
 public List<Map<String,Object>> listServices(long billerId){
  List<Map<String,Object>> services=jdbc.queryForList("SELECT ServiceID,BillerID,Name,MinAmount,MaxAmount,Active FROM [Service] WHERE BillerID=? AND Active=1 ORDER BY Name",billerId);
  services.forEach(service -> service.put("requiredFields", inputFields(((Number)service.get("ServiceID")).longValue())));
  return services;
 }
 @Transactional public long createService(long billerId,String name,BigDecimal min,BigDecimal max){validateService(name,min,max);long id=jdbc.queryForObject("INSERT INTO [Service](BillerID,Name,MinAmount,MaxAmount,Active) VALUES(?,?,?,?,1); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)",Long.class,billerId,name,min,max);audit("SERVICE_CREATED","Service "+id+" created for biller "+billerId);return id;}
 @Transactional public void updateService(long id,String name,BigDecimal min,BigDecimal max){
  validateService(name,min,max);
  if(jdbc.update("UPDATE [Service] SET Name=?,MinAmount=?,MaxAmount=? WHERE ServiceID=?",name,min,max,id)==0)
   throw new IllegalArgumentException("Service not found");
  audit("SERVICE_UPDATED","Service "+id+" updated");
 }
 @Transactional public void setServiceActive(long id,boolean active){
  if(jdbc.update("UPDATE [Service] SET Active=? WHERE ServiceID=?",active,id)==0)
   throw new IllegalArgumentException("Service not found");
  audit(active?"SERVICE_ENABLED":"SERVICE_DISABLED","Service "+id);
 }
 public Map<String,Object> getService(long id){
  Map<String,Object> service=jdbc.queryForMap("SELECT ServiceID,BillerID,Name,MinAmount,MaxAmount,Active FROM [Service] WHERE ServiceID=?",id);
  service.put("requiredFields",inputFields(id));
  return service;
 }
 private List<Map<String,Object>> inputFields(long serviceId){
  return jdbc.queryForList("SELECT FieldID,FieldName,DisplayLabel,DataType,IsRequired FROM ServiceInputField WHERE ServiceID=? ORDER BY FieldID",serviceId);
 }
 private void audit(String action,String reason){jdbc.update("INSERT INTO AuditLog(PaymentID,CustomerID,Action,PerformedBy,Timestamp,Reason) VALUES(NULL,NULL,?,?,SYSUTCDATETIME(),?)",action,"ADMIN_API",reason);}
 private void validateService(String name,BigDecimal min,BigDecimal max){
  if(name==null||name.isBlank()||min==null||max==null||min.signum()<0||max.compareTo(min)<0)
   throw new IllegalArgumentException("Invalid service name or amount range");
 }
}
