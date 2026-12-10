package cl.krisis.api;

import cl.krisis.model.KrisisModels.*;
import cl.krisis.service.KrisisService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/gamification")
public class GamificationController {
    private final KrisisService service;
    public GamificationController(KrisisService service) { this.service=service; }
    @GetMapping("/cosmetics") public List<CosmeticDto> cosmetics() { return service.cosmetics(); }
    @GetMapping("/inventory") public List<InventoryItemDto> inventory(@RequestHeader(value="Authorization",required=false) String auth) { return service.inventory(auth); }
    @PostMapping("/cosmetics/{id}/purchase") @ResponseStatus(HttpStatus.CREATED) public InventoryItemDto purchase(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id) { return service.purchaseCosmetic(auth,id); }
    @PostMapping("/cosmetics/{id}/equip") public InventoryItemDto equip(@RequestHeader(value="Authorization",required=false) String auth,@PathVariable String id) { return service.equipCosmetic(auth,id); }
    @GetMapping("/rankings") public List<RankingEntryDto> ranking(@RequestParam(required=false) String countryCode, @RequestParam(required=false) Integer limit) { return service.ranking(countryCode,limit); }
}
