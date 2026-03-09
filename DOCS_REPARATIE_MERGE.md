# Documentație Reparație Eroare Merge (HTTP 400)

Acest document detaliază modificările efectuate pentru a rezolva problema eșuării operațiunii de merge în aplicația GitWatch pentru Wear OS.

## 1. Problema Identificată
Utilizatorul primea o eroare generică `Merge failed: HTTP 400` atunci când încerca să integreze (merge) un Pull Request care avea conflicte sau nu era într-o stare validă. 
- **Cauza în Backend:** Endpoint-ul returna o eroare `HTTP 400 Bad Request` cu un mesaj brut de la GitHub (adesea format JSON neprocesat).
- **Cauza în App:** Interfața permitea apăsarea butonului "MERGE" chiar dacă PR-ul nu era integrabil (`mergeable: false`).

## 2. Soluția Implementată

### A. Îmbunătățiri Backend (`backend/main.py`)
Am refăcut logica funcției `merge_pull` pentru a fi mai robustă:
- **Validări Prealabile:** Acum verificăm dacă PR-ul este `open` și dacă `mergeable` este `True` înainte de a încerca orice metodă de merge.
- **ActionResult vs HTTPException:** În loc să aruncăm o eroare 400 (care blochează aplicația), returnăm un obiect `ActionResult` cu `success: False` și un mesaj descriptiv.
- **Parsing Mesaje GitHub:** Am adăugat logică pentru a extrage mesajul de eroare lizibil din răspunsurile JSON brute transmise de API-ul GitHub.

### B. Actualizări Aplicație Android (Wear OS)

#### `PrListScreen.kt`
- **Dezactivare Buton:** Butonul **MERGE** este acum dezactivat (`enabled = pr.mergeable`) dacă PR-ul are conflicte.
- **Mesaj de Stare:** Am adăugat un text de avertizare sub formă de notificare ("Cannot merge: Conflicts or pending checks") care apare doar când butonul este dezactivat.
- **Culori Dinamice:** Butonul își schimbă culoarea în `BackgroundDim` pentru a indica vizual starea de inactivitate.

#### `Components.kt`
- **Design System:** Am adăugat culorile lipsă în obiectul `GwColors` (`BackgroundDim` și `OnSurfaceDisabled`) pentru a suporta stările dezactivate ale elementelor de UI conform ghidurilor Material Design pentru Wear OS.

## 3. Optimizări de Performanță și Memorie

### A. Fluidizarea UI (Eliminare "Skipped Frames")
- **Mutare pe Fire Secundare:** Toate apelurile API și procesările de date din `GitWatchViewModel` au fost mutate de pe firul principal (Main Thread) pe `Dispatchers.IO`. Acest lucru previne blocarea interfeței la pornirea aplicației sau la încărcarea listelor mari de repo-uri.
- **Procesare Asincronă:** Filtrarea și deduplicarea evenimentelor webhooks se face acum folosind `Dispatchers.Default` pentru a nu suprasolicita procesorul ceasului.

### B. Gestionarea Memoriei (Prevenire OutOfMemory)
- **Singleton API:** Am transformat `GitWatchApi` într-un singleton partajat. Aceasta asigură reutilizarea instanțelor de `OkHttpClient` și `Retrofit`, reducând consumul de RAM și numărul de fire de execuție deschise.
- **Cache Limitat:** Hărțile de cache din ViewModel (`repoDetailCache`, `commitsCache`, etc.) au acum o limită de 15 elemente. Când limita este atinsă, cele mai vechi date sunt eliminate automat (`manageCache`), prevenind creșterea infinită a memoriei ocupate.

## 4. Rezultat Final
- **Stabilitate:** Utilizatorul nu mai poate iniția un merge destinat eșecului, iar aplicația este protejată împotriva prăbușirilor de tip OutOfMemory.
- **Claritate:** Mesajele de eroare sunt acum lizibile și contextuale.
- **Viteză:** Pornirea aplicației este mult mai rapidă, iar tranzițiile între ecrane sunt fluide, fără sacadări (eliminarea jank-ului detectat în loguri).
