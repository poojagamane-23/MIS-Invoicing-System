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

    public CustomerService(ClientRepository clients,ClientGroupRepository groups,
                           ChainRepository chains,BrandRepository brands,SubzoneRepository subzones){
        this.clients=clients;this.groups=groups;this.chains=chains;this.brands=brands;this.subzones=subzones;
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
                ClientGroup g=existingId==null?new ClientGroup():find(groups,existingId);
                setMaster(g,recordId,request);
                g.chain=optional(chains,request.chainId());g.subzone=optional(subzones,request.subzoneId());
                // An existing group cannot be restricted in a way that invalidates clients.
                for(Client c:clients.findAll())if(c.clientGroup.id.equals(recordId)){
                    require(g.chain==null||g.chain.id.equals(c.clientChain.id),"Group chain conflicts with an existing client");
                    require(g.subzone==null||g.subzone.id.equals(c.clientSubzone.id),"Group subzone conflicts with an existing client");
                }
                yield groups.save(g);
            }
            case "chains" -> {
                Chain c=existingId==null?new Chain():find(chains,existingId);setMaster(c,recordId,request);yield chains.save(c);
            }
            case "brands" -> {
                Brand b=existingId==null?new Brand():find(brands,existingId);setMaster(b,recordId,request);
                b.chain=optional(chains,request.chainId());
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
    public void deleteMaster(String resource,String id){
        JpaRepository<? extends NamedEntity,String> repo=masterRepository(resource);
        find(repo,id);repo.deleteById(id);repo.flush();
    }

    public List<Client> listClients(){return clients.findAll();}
    public Client getClient(String id){return find(clients,id);}
    public Client saveClient(String existingId,ClientRequest r){
        Client c=existingId==null?new Client():find(clients,existingId);
        if(existingId==null)c.id=id("CL");
        c.name=r.name().trim();c.email=r.email();c.phone=r.phone();c.gstin=r.gstin();
        c.organization=r.organization();c.address=r.address();
        c.clientGroup=find(groups,r.group());c.clientChain=find(chains,r.chain());
        c.clientBrand=find(brands,r.brand());c.clientSubzone=find(subzones,r.subzone());
        require(c.clientGroup.chain==null||c.clientGroup.chain.id.equals(c.clientChain.id),"Client chain differs from group chain");
        require(c.clientGroup.subzone==null||c.clientGroup.subzone.id.equals(c.clientSubzone.id),"Client subzone differs from group subzone");
        require(c.clientBrand.chain==null||c.clientBrand.chain.id.equals(c.clientChain.id),"Client chain differs from brand chain");
        return clients.save(c);
    }
    public void deleteClient(String id){find(clients,id);clients.deleteById(id);clients.flush();}
}
