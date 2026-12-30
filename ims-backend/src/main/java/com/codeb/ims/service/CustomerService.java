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
    private final EstimateRepository estimates;
    private final InvoiceRepository invoices;

    public CustomerService(ClientRepository clients,ClientGroupRepository groups,
                           ChainRepository chains,BrandRepository brands,SubzoneRepository subzones,
                           ChainNumberRepository numbers,EstimateRepository estimates,InvoiceRepository invoices){
        this.clients=clients;this.groups=groups;this.chains=chains;this.brands=brands;this.subzones=subzones;this.numbers=numbers;this.estimates=estimates;this.invoices=invoices;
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
                if(request.subzoneId()!=null&&!request.subzoneId().isBlank())
                    g.subzone=find(subzones,request.subzoneId());
                for(Client c:clients.findAll())if(c.clientGroup.id.equals(recordId)){
                    require(c.clientChain.customerGroup!=null||g.chain==null||g.chain.id.equals(c.clientChain.id),"Group chain conflicts with an existing client");
                    require(g.subzone==null||g.subzone.id.equals(c.clientSubzone.id),"Group subzone conflicts with an existing client");
                }
                yield groups.saveAndFlush(g);
            }
            case "chains" -> throw new IllegalArgumentException("Use the Chain Management endpoint");
            case "brands" -> {
                Brand b=existingId==null?new Brand():find(brands,existingId);setMaster(b,recordId,request);
                if(request.chainId()!=null&&!request.chainId().isBlank()){
                    b.chain=lockedChain(request.chainId());
                    require(b.chain.isActive,"Select an active chain");
                }
                for(Client c:clients.findAll())if(c.clientBrand.id.equals(recordId))
                    require(b.chain==null||b.chain.id.equals(c.clientChain.id),"Brand chain conflicts with an existing client");
                yield brands.save(b);
            }
            case "subzones" -> {
                Subzone z=existingId==null?new Subzone():find(subzones,existingId);setMaster(z,recordId,request);yield subzones.save(z);
            }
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
            ||groups.existsByChain_IdAndIdNot(chain.id,group.id),"Chain has existing customer or group relationships; cannot change to this group.");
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
        c.clientBrand=find(brands,r.brand());c.clientSubzone=find(subzones,r.subzone());
        require(c.clientChain.customerGroup!=null||c.clientGroup.chain==null||c.clientGroup.chain.id.equals(c.clientChain.id),"Client chain differs from group chain");
        require(c.clientGroup.subzone==null||c.clientGroup.subzone.id.equals(c.clientSubzone.id),"Client subzone differs from group subzone");
        require(c.clientBrand.chain==null||c.clientBrand.chain.id.equals(c.clientChain.id),"Client chain differs from brand chain");
        return clients.save(c);
    }
    public void deleteClient(String id){find(clients,id);clients.deleteById(id);clients.flush();}
}
