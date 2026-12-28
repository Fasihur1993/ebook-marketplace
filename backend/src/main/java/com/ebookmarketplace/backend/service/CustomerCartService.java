package com.ebookmarketplace.backend.service;

import com.ebookmarketplace.backend.dto.*;
import com.ebookmarketplace.backend.entity.*;
import com.ebookmarketplace.backend.exception.ResourceNotFoundException;
import com.ebookmarketplace.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;

@Service
public class CustomerCartService {
    private final CartEntryRepository entries; private final EbookRepository ebooks; private final PhysicalBookRepository physicalBooks;
    private final PurchaseRepository purchases; private final CurrentUserService currentUser;
    public CustomerCartService(CartEntryRepository entries,EbookRepository ebooks,PhysicalBookRepository physicalBooks,PurchaseRepository purchases,CurrentUserService currentUser){this.entries=entries;this.ebooks=ebooks;this.physicalBooks=physicalBooks;this.purchases=purchases;this.currentUser=currentUser;}
    @Transactional(readOnly=true) public CartResponse get(Jwt jwt){User user=currentUser.getRequiredUser(jwt);return response(entries.findAllByUserIdOrderById(user.getId()));}
    @Transactional public CartResponse add(Jwt jwt,CartItemRequest request){User user=currentUser.getRequiredUser(jwt);validate(user,request.productType(),request.productId(),request.quantity());CartEntry entry=entries.findByUserIdAndProductTypeAndProductId(user.getId(),request.productType(),request.productId()).orElse(null);if(entry==null)entries.save(new CartEntry(user,request.productType(),request.productId(),request.quantity()));else{int quantity=request.productType()==CartProductType.DIGITAL?1:entry.getQuantity()+request.quantity();validate(user,request.productType(),request.productId(),quantity);entry.setQuantity(quantity);}return get(user);}
    @Transactional public CartResponse set(Jwt jwt,CartProductType type,Long productId,int quantity){User user=currentUser.getRequiredUser(jwt);validate(user,type,productId,quantity);CartEntry entry=entries.findByUserIdAndProductTypeAndProductId(user.getId(),type,productId).orElseThrow(()->new ResourceNotFoundException("Cart item not found"));entry.setQuantity(quantity);return get(user);}
    @Transactional public CartResponse remove(Jwt jwt,CartProductType type,Long productId){User user=currentUser.getRequiredUser(jwt);entries.findByUserIdAndProductTypeAndProductId(user.getId(),type,productId).ifPresent(entries::delete);return get(user);}
    @Transactional public CartResponse merge(Jwt jwt,List<CartItemRequest> localItems){User user=currentUser.getRequiredUser(jwt);if(localItems!=null)for(CartItemRequest item:localItems){if(item==null||item.productType()==null||item.productId()==null)continue;int quantity=item.productType()==CartProductType.DIGITAL?1:Math.max(1,item.quantity());CartEntry existing=entries.findByUserIdAndProductTypeAndProductId(user.getId(),item.productType(),item.productId()).orElse(null);int requested=existing==null?quantity:(item.productType()==CartProductType.DIGITAL?1:Math.max(existing.getQuantity(),quantity));try{validate(user,item.productType(),item.productId(),requested);if(existing==null)entries.save(new CartEntry(user,item.productType(),item.productId(),requested));else existing.setQuantity(requested);}catch(IllegalArgumentException|ResourceNotFoundException ignored){}}return get(user);}
    public List<CartEntry> getEntries(Long userId){return entries.findAllByUserIdOrderById(userId);}
    public void clear(Long userId){entries.deleteAllByUserId(userId);}
    @Transactional public void clearForUser(Jwt jwt){User user=currentUser.getRequiredUser(jwt);entries.deleteAllByUserId(user.getId());}
    private void validate(User user,CartProductType type,Long id,int quantity){if(quantity<1)throw new IllegalArgumentException("Quantity must be at least one");if(type==CartProductType.DIGITAL){if(quantity!=1)throw new IllegalArgumentException("Digital books can only be added once");Ebook book=ebooks.findById(id).orElseThrow(()->new ResourceNotFoundException("Ebook not found"));if(book.getStatus()!=EbookStatus.PUBLISHED||book.getPdfStoragePath()==null)throw new IllegalArgumentException("Product is unavailable");if(purchases.existsByUserIdAndEbookId(user.getId(),id))throw new IllegalArgumentException("You already own this ebook");}else{PhysicalBook book=physicalBooks.findById(id).orElseThrow(()->new ResourceNotFoundException("Physical book not found"));if(book.getStatus()!=PhysicalBookStatus.PUBLISHED)throw new IllegalArgumentException("Product is unavailable");if(book.getAvailableQuantity()<quantity)throw new IllegalArgumentException("OUT_OF_STOCK: Only "+book.getAvailableQuantity()+" copies are available");}}
    private CartResponse get(User user){return response(entries.findAllByUserIdOrderById(user.getId()));}
    private CartResponse response(List<CartEntry> list){return new CartResponse(list.stream().map(entry->{if(entry.getProductType()==CartProductType.DIGITAL){Ebook b=ebooks.findById(entry.getProductId()).orElse(null);if(b==null)return null;return new CartItemResponse(CartProductType.DIGITAL,b.getId(),b.getTitle(),b.getSlug(),b.getPrice(),b.getCurrency(),entry.getQuantity(),1,false);}PhysicalBook b=physicalBooks.findById(entry.getProductId()).orElse(null);if(b==null)return null;return new CartItemResponse(CartProductType.PHYSICAL,b.getId(),b.getTitle(),b.getSlug(),b.getPrice(),b.getCurrency(),entry.getQuantity(),b.getAvailableQuantity(),true);}).filter(java.util.Objects::nonNull).toList());}
}
