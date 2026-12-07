package com.tenantflow;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
class InvoiceController {
    private final InvoiceService invoices;

    @GetMapping
    List<InvoiceService.View> list() { return invoices.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InvoiceService.View create(@Valid @RequestBody InvoiceService.Request input) { return invoices.create(input); }

    @PatchMapping("/{id}/pay")
    InvoiceService.View pay(@PathVariable long id) { return invoices.pay(id); }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> pdf(@PathVariable long id) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"invoice-" + id + ".pdf\"").body(invoices.pdf(id));
    }
}
