package com.molinex.platform.iam.application.internal.commandservices;
import com.molinex.platform.iam.application.commandservices.*;
import com.molinex.platform.iam.application.internal.outboundservices.acl.RegistrationPurchaseAccess;
import com.molinex.platform.iam.domain.model.commands.RegisterPaidMillOwnerCommand;
import com.molinex.platform.shared.application.result.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
@Service @RequiredArgsConstructor
public class PaidOwnerRegistrationCommandServiceImpl implements PaidOwnerRegistrationCommandService {
 private final MillCommandService registrations;
 private final RegistrationPurchaseAccess purchases;
 private final TransactionTemplate transactions;
 public Result<RegisteredMillOwner,ApplicationError> handle(RegisterPaidMillOwnerCommand c){
  Result<RegisteredMillOwner,ApplicationError> reserved=transactions.execute(tx->purchases.verify(c.purchaseId(),c.purchaseToken(),c.registration().email()).flatMap(proof->{
   if(proof.userId()!=null)return Result.success(new RegisteredMillOwner(
     new com.molinex.platform.iam.domain.model.valueobjects.UserId(proof.userId().intValue()),
     new com.molinex.platform.iam.domain.model.valueobjects.MillId(proof.millId())));
   var result=registrations.handle(c.registration());
   if(result.isFailure()){tx.setRollbackOnly();return result;}
   var owner=result.toOptional().orElseThrow();
   purchases.reserve(c.purchaseId(),owner.userId().value(),owner.millId().value());
   return result;
  }));
  return reserved.map(owner->{
   purchases.attach(c.purchaseId(),owner.userId().value(),owner.millId().value());
   return owner;
  });
 }
}
