package com.codeb.ims.service;

import com.codeb.ims.dto.Requests.*;
import com.codeb.ims.entity.*;
import com.codeb.ims.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
import static com.codeb.ims.service.ServiceSupport.*;

@Service
@Transactional
public class CustomerService {
    private final ClientRepository clients;
    private final ClientGroupRepository groups;
    private final ChainRepository chains;
    private final BrandRepository brands;
    private final SubzoneRepository subzones;
    private final ChainNumberRepository numbers;
    private final BrandNumberRepository brandNumbers;
    private final ZoneNumberRepository zoneNumbers;
    private final EstimateRepository estimates;
    private final InvoiceRepository invoices;

    public CustomerService(ClientRepository clients,ClientGroupRepository groups,
                           ChainRepository chains,BrandRepository brands,SubzoneRepository subzones,
                           ChainNumberRepository numbers,BrandNumberRepository brandNumbers,ZoneNumberRepository zoneNumbers,EstimateRepository estimates,InvoiceRepository invoices){
        this.clients=clients;this.groups=groups;this.chains=chains;this.brands=brands;this.subzones=subzones;this.numbers=numbers;this.brandNumbers=brandNumbers;this.zoneNumbers=zoneNumbers;this.estimates=estimates;this.invoices=invoices;
    }

    public List<? extends NamedEntity> listMaster(String resource){return masterRepository(resource).findAll();}
    public NamedEntity getMaster(String resource,String id){return find(masterRepository(resource),id);}

    private JpaRepository<? extends NamedEntity,String> masterRepository(String resource){
        return switch(resource){
            case "groups" -> groups; case "chains" -> chains;
            case "brands" -> brands; case "subzones" -> subzones;
            default -> throw new IllegalArgumentException("Unknown master");
        };
    }
    public NamedEntity saveMaster(String resource,String existingId,Master request){
        String prefix=switch(resource){case "groups"->"GR";case "chains"->"CH";case "brands"->"BR";default->"SZ";};
        String recordId=existingId!=null?existingId:request.id()!=null?request.id():id(prefix);
        if(existingId==null)conflict(masterRepository(resource).existsById(recordId),"ID already exists");
        if(existingId!=null&&request.id()!=null)require(existingId.equals(request.id()),"ID cannot be changed");
        return switch(resource){
            case "groups" -> {
                ClientGroup g=existingId==null?new ClientGroup():lockedGroup(existingId);
                String name=request.name().trim();
                require(!name.isBlank(),"Group name is required");
                conflict(groups.existsByNameIgnoreCaseAndIdNot(name,recordId),"Group name already exists");
                g.id=recordId;
                g.name=name;
                // A name-only edit must preserve existing relationships and description.
                if(request.description()!=null)g.description=request.description();
                if(request.chainId()!=null&&!request.chainId().isBlank()){
                    require(g.isActive,"Inactive groups cannot be linked to a chain");
                    require(g.chain==null||g.chain.id.equals(request.chainId()),"Existing group chain cannot be changed here");
                    g.chain=lockedChain(request.chainId());
                    require(g.chain.isActive,"Select an active chain");
                    require(g.chain.customerGroup==null||g.chain.customerGroup.id.equals(recordId),"Chain belongs to a different group");
                }
                if(request.subzoneId()!=null&&!request.subzoneId().isBlank()){
                    g.subzone=lockedSubzone(request.subzoneId());
                    require(g.subzone.isActive&&!g.subzone.getNeedsSetup(),"Select an active, configured zone");
                    require(recordId.equals(g.subzone.getGroupId()),"Zone belongs to a different group");
                }
                for(Client c:clients.findAll())if(c.clientGroup.id.equals(recordId)){
                    require(c.clientChain.customerGroup!=null||g.chain==null||g.chain.id.equals(c.clientChain.id),"Group chain conflicts with an existing client");
                    require(g.subzone==null||g.subzone.id.equals(c.clientSubzone.id),"Group subzone conflicts with an existing client");
                }
                yield groups.saveAndFlush(g);
            }
            case "chains" -> throw new IllegalArgumentException("Use the Chain Management endpoint");
            case "brands" -> throw new IllegalArgumentException("Use the Brand Management endpoint");
            case "subzones" -> throw new IllegalArgumentException("Use the Zone Management endpoint");
            default -> throw new IllegalArgumentException("Unknown master");
        };
    }
    private void setMaster(NamedEntity e,String id,Master request){
        e.id=id;e.name=request.name().trim();e.description=request.description();
    }
    private ClientGroup lockedGroup(String id){
        return groups.findForUpdate(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.NOT_FOUND,"Group not found"));
    }

    public ClientGroup setGroupActive(String id,boolean active){
        ClientGroup group=lockedGroup(id);
        if(!active&&group.isActive){
            conflict(group.chain!=null||chains.existsByCustomerGroup_Id(id)||clients.existsByClientGroup_Id(id),
                "Cannot deactivate this group because it is linked to a chain or client.");
        }
        group.isActive=active;
        return groups.saveAndFlush(group);
    }

    public void deleteMaster(String resource,String id){
        if("groups".equals(resource)){
            setGroupActive(id,false);
            return;
        }
        if("chains".equals(resource)){setChainActive(id,false);return;}
        if("brands".equals(resource)){setBrandActive(id,false);return;}
        if("subzones".equals(resource)){setZoneActive(id,false);return;}
        JpaRepository<? extends NamedEntity,String> repo=masterRepository(resource);
        find(repo,id);repo.deleteById(id);repo.flush();
    }

    private Chain lockedChain(String id){
        return chains.findForUpdate(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.NOT_FOUND,"Chain not found"));
    }

    public List<Chain> listChains(String groupId){
        return chains.findAll().stream().filter(c->groupId==null||groupId.isBlank()||groupId.equals(c.getGroupId())).toList();
    }

    public Chain saveChain(String existingId,ChainRequest request){
        String name=request.companyName().trim();
        String gst=request.gstnNo().trim().toUpperCase(Locale.ROOT);
        require(!name.isBlank(),"Company name is required");
        require(gst.matches("[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]"),"Enter a valid 15-character GSTN format");
        ClientGroup group=lockedGroup(request.groupId());
        require(group.isActive,"Select an active group");
        Chain chain=existingId==null?new Chain():lockedChain(existingId);
        if(existingId==null)chain.id=id("CH");
        conflict(chains.existsByGstnNoIgnoreCaseAndIdNot(gst,chain.id),"GSTN number already exists");
        // Cannot move a chain to a group which contradicts existing customer or legacy group links.
        conflict(clients.existsByClientChain_IdAndClientGroup_IdNot(chain.id,group.id)
            ||groups.existsByChain_IdAndIdNot(chain.id,group.id)
            ||groups.existsBySubzone_Brand_Chain_IdAndIdNot(chain.id,group.id),"Chain has existing customer or group relationships; cannot change to this group.");
        if(chain.chainId==null)chain.chainId=numbers.saveAndFlush(new ChainNumber()).id;
        chain.name=name;
        chain.companyName=name;
        chain.gstnNo=gst;
        chain.customerGroup=group;
        return chains.saveAndFlush(chain);
    }

    public Chain setChainActive(String id,boolean active){
        Chain chain=lockedChain(id);
        if(!active&&chain.isActive){
            conflict(brands.existsByChain_Id(id),"Cannot deactivate this chain because it is linked to a brand.");
            conflict(clients.existsByClientChain_Id(id)||groups.existsByChain_Id(id)
                ||estimates.existsByChain_Id(id)||invoices.existsByChain_Id(id),
                "Cannot deactivate this chain because it has existing customer, group or billing relationships.");
        }
        if(active){
            require(!chain.getNeedsSetup(),"Complete the chain details before reactivation");
            require(chain.customerGroup.isActive,"Select an active group before reactivation");
        }
        chain.isActive=active;
        return chains.saveAndFlush(chain);
    }

    private Brand lockedBrand(String id){
        return brands.findForUpdate(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.NOT_FOUND,"Brand not found"));
    }
    private Subzone lockedSubzone(String id){
        return subzones.findForUpdate(id).orElseThrow(()->new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.NOT_FOUND,"Subzone not found"));
    }

    public List<Brand> listBrands(String chainId,String groupId){
        return brands.findAll().stream()
            .filter(b->chainId==null||chainId.isBlank()||chainId.equals(b.getChainId()))
            .filter(b->groupId==null||groupId.isBlank()||groupId.equals(b.getGroupId()))
            .toList();
    }

    public Brand saveBrand(String existingId,BrandRequest request){
        String name=request.brandName().trim();
        require(!name.isBlank()&&name.length()<=50,"Brand name must contain 1 to 50 characters");
        Chain chain=lockedChain(request.chainId());
        require(chain.isActive&&!chain.getNeedsSetup(),"Select an active, configured company");
        Brand brand=existingId==null?new Brand():lockedBrand(existingId);
        if(existingId==null){
            brand.id=request.id()==null?id("BR"):request.id();
            conflict(brands.existsById(brand.id),"ID already exists");
        }else if(request.id()!=null) require(existingId.equals(request.id()),"ID cannot be changed");
        conflict(clients.existsByClientBrand_IdAndClientChain_IdNot(brand.id,chain.id),
            "Cannot change company because this brand has clients linked to another company.");
        conflict(groups.existsBySubzone_Brand_IdAndIdNot(brand.id,chain.getGroupId()),
            "Cannot change company because a zone is linked to another group.");
        if(brand.brandId==null)brand.brandId=brandNumbers.saveAndFlush(new BrandNumber()).id;
        brand.name=name;
        brand.brandName=name;
        brand.chain=chain;
        return brands.saveAndFlush(brand);
    }

    public Brand setBrandActive(String id,boolean active){
        // Zone assignment and client assignment lock the same brand row.
        Brand brand=lockedBrand(id);
        if(!active&&brand.isActive){
            conflict(subzones.existsByBrand_Id(id),"Cannot deactivate this brand because it is linked to a zone.");
            conflict(clients.existsByClientBrand_Id(id),"Cannot deactivate this brand because it is linked to a client.");
        }
        if(active){
            require(!brand.getNeedsSetup(),"Complete the brand details before reactivation");
            require(brand.chain.isActive,"Select an active company before reactivation");
        }
        brand.isActive=active;
        return brands.saveAndFlush(brand);
    }

    public List<Subzone> listZones(String brandId,String chainId,String groupId){
        return subzones.findAll().stream()
            .filter(z->brandId==null||brandId.isBlank()||brandId.equals(z.getBrandId()))
            .filter(z->chainId==null||chainId.isBlank()||chainId.equals(z.getChainId()))
            .filter(z->groupId==null||groupId.isBlank()||groupId.equals(z.getGroupId()))
            .toList();
    }

    public Subzone saveZone(String existingId,ZoneRequest request){
        String name=request.zoneName().trim();
        require(!name.isBlank()&&name.length()<=50,"Zone name must contain 1 to 50 characters");
        Brand brand=lockedBrand(request.brandId());
        require(brand.isActive&&!brand.getNeedsSetup()&&brand.chain.isActive,"Select an active, configured brand");
        Subzone zone=existingId==null?new Subzone():lockedSubzone(existingId);
        if(existingId==null){
            zone.id=request.id()==null?id("SZ"):request.id();
            conflict(subzones.existsById(zone.id),"ID already exists");
        }else if(request.id()!=null) require(existingId.equals(request.id()),"ID cannot be changed");
        conflict(clients.existsByClientSubzone_IdAndClientBrand_IdNot(zone.id,brand.id),
            "Cannot change brand because the zone has clients linked to another brand.");
        conflict(groups.existsBySubzone_IdAndIdNot(zone.id,brand.getGroupId()),
            "Cannot change brand because the zone is linked to another group.");
        if(zone.zoneId==null)zone.zoneId=zoneNumbers.saveAndFlush(new ZoneNumber()).id;
        zone.name=name;
        zone.zoneName=name;
        zone.brand=brand;
        return subzones.saveAndFlush(zone);
    }

    public Subzone setZoneActive(String id,boolean active){
        Subzone zone=lockedSubzone(id);
        if(active){
            require(!zone.getNeedsSetup(),"Complete the zone details before reactivation");
            require(zone.brand.isActive&&zone.brand.chain.isActive,"Select an active brand and company before reactivation");
        }
        // Retain historical client/group relationships. New assignments reject inactive zones.
        zone.isActive=active;
        return subzones.saveAndFlush(zone);
    }

    public List<Client> listClients(){return clients.findAll();}
    public Client getClient(String id){return find(clients,id);}
    public Client saveClient(String existingId,ClientRequest r){
        Client c=existingId==null?new Client():find(clients,existingId);
        if(existingId==null)c.id=id("CL");
        c.name=r.name().trim();c.email=r.email();c.phone=r.phone();c.gstin=r.gstin();
        c.organization=r.organization();c.address=r.address();
        // Serialize group assignment with soft deletion to prevent new links to inactive groups.
        c.clientGroup=lockedGroup(r.group());
        require(c.clientGroup.isActive,"Select an active group");
        c.clientChain=lockedChain(r.chain());
        require(c.clientChain.isActive,"Select an active chain");
        require(c.clientChain.customerGroup==null||c.clientChain.customerGroup.id.equals(c.clientGroup.id),"Chain belongs to a different group");
        c.clientBrand=lockedBrand(r.brand());
        require(c.clientBrand.isActive&&!c.clientBrand.getNeedsSetup(),"Select an active, configured brand");
        c.clientSubzone=lockedSubzone(r.subzone());
        require(c.clientSubzone.isActive&&!c.clientSubzone.getNeedsSetup(),"Select an active, configured zone");
        require(c.clientSubzone.brand.id.equals(c.clientBrand.id),"Subzone belongs to a different brand");
        require(c.clientChain.customerGroup!=null||c.clientGroup.chain==null||c.clientGroup.chain.id.equals(c.clientChain.id),"Client chain differs from group chain");
        require(c.clientGroup.subzone==null||c.clientGroup.subzone.id.equals(c.clientSubzone.id),"Client subzone differs from group subzone");
        require(c.clientBrand.chain==null||c.clientBrand.chain.id.equals(c.clientChain.id),"Client chain differs from brand chain");
        return clients.save(c);
    }
    public void deleteClient(String id){find(clients,id);clients.deleteById(id);clients.flush();}
}
