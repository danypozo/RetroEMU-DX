import os

filepath = "app/src/main/java/com/example/SettingsScreen.kt"

with open(filepath, "r", encoding="utf-8") as f:
    content = f.read()

# Let's locate the misaligned block and replace it with the clean, perfectly formatted code
broken_pattern = """                                         isLocalCoreForSystem = { c ->
                                             val n = c.fileName.lowercase()
                                             n.contains("handy") || n.contains("beetle_lynx") || n.contains("mednafen_lynx") || n.contains("lynx")
                                         }
                                  20 -> {"""

pos = content.find(broken_pattern)
if pos != -1:
    # Find the trailing leftover Lynx block that got pushed down
    end_pattern = """                                         isOnlineCoreForSystem = { c ->
                                             val n = (c.id + " " + c.displayName).lowercase()
                                             n.contains("handy") || n.contains("beetle_lynx") || n.contains("mednafen_lynx") || n.contains("lynx")
                                         }
                                     )
                                 }"""
    end_pos = content.find(end_pattern, pos)
    if end_pos != -1:
        replace_end = end_pos + len(end_pattern)
        
        # Now replace everything from pos to replace_end with the correct, clean code:
        correct_block = """                                         isLocalCoreForSystem = { c ->
                                             val n = c.fileName.lowercase()
                                             n.contains("handy") || n.contains("beetle_lynx") || n.contains("mednafen_lynx") || n.contains("lynx")
                                         },
                                         isOnlineCoreForSystem = { c ->
                                             val n = (c.id + " " + c.displayName).lowercase()
                                             n.contains("handy") || n.contains("beetle_lynx") || n.contains("mednafen_lynx") || n.contains("lynx")
                                         }
                                     )
                                 }
                                 20 -> {
                                     // 🕹️ CAPCOM CPS1 (FINALBURN NEO)
                                     SystemRetroSettingsSection(
                                         systemTitle = "Capcom CPS1",
                                         systemTag = "CPS1",
                                         cpuSpec = "Motorola 68000 • 10.0 MHz base",
                                         nominalMhz = 10.0f,
                                         currentOverclock = 1.0f,
                                         preferredCoreFile = state.preferredCps1CoreFile,
                                         accentColor = Color(0xFFE53935),
                                         state = state,
                                         onSetCpuOverclockForSystem = { _, _ -> },
                                         onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                                         onSelectActiveCore = onSelectActiveCore,
                                         onDownloadCore = onDownloadCore,
                                         onDeleteCoreClick = { coreToDelete = it },
                                         isLocalCoreForSystem = { c ->
                                             val n = c.fileName.lowercase()
                                             n.contains("fbneo") || n.contains("fbalpha")
                                         },
                                         isOnlineCoreForSystem = { c ->
                                             val n = (c.id + " " + c.displayName).lowercase()
                                             n.contains("fbneo") || n.contains("fbalpha")
                                         }
                                     )
                                 }
                                 21 -> {
                                     // 🕹️ CAPCOM CPS2 (FINALBURN NEO)
                                     SystemRetroSettingsSection(
                                         systemTitle = "Capcom CPS2",
                                         systemTag = "CPS2",
                                         cpuSpec = "Motorola 68000 • 16.0 MHz base",
                                         nominalMhz = 16.0f,
                                         currentOverclock = 1.0f,
                                         preferredCoreFile = state.preferredCps2CoreFile,
                                         accentColor = Color(0xFF1E88E5),
                                         state = state,
                                         onSetCpuOverclockForSystem = { _, _ -> },
                                         onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                                         onSelectActiveCore = onSelectActiveCore,
                                         onDownloadCore = onDownloadCore,
                                         onDeleteCoreClick = { coreToDelete = it },
                                         isLocalCoreForSystem = { c ->
                                             val n = c.fileName.lowercase()
                                             n.contains("fbneo") || n.contains("fbalpha")
                                         },
                                         isOnlineCoreForSystem = { c ->
                                             val n = (c.id + " " + c.displayName).lowercase()
                                             n.contains("fbneo") || n.contains("fbalpha")
                                         }
                                     )
                                 }
                                 22 -> {
                                     // 🕹️ CAPCOM CPS3 (FINALBURN NEO)
                                     SystemRetroSettingsSection(
                                         systemTitle = "Capcom CPS3",
                                         systemTag = "CPS3",
                                         cpuSpec = "Hitachi SH-2 • 25.0 MHz base",
                                         nominalMhz = 25.0f,
                                         currentOverclock = 1.0f,
                                         preferredCoreFile = state.preferredCps3CoreFile,
                                         accentColor = Color(0xFF8E24AA),
                                         state = state,
                                         onSetCpuOverclockForSystem = { _, _ -> },
                                         onSetPreferredCoreForSystem = onSetPreferredCoreForSystem,
                                         onSelectActiveCore = onSelectActiveCore,
                                         onDownloadCore = onDownloadCore,
                                         onDeleteCoreClick = { coreToDelete = it },
                                         isLocalCoreForSystem = { c ->
                                             val n = c.fileName.lowercase()
                                             n.contains("fbneo") || n.contains("fbalpha")
                                         },
                                         isOnlineCoreForSystem = { c ->
                                             val n = (c.id + " " + c.displayName).lowercase()
                                             n.contains("fbneo") || n.contains("fbalpha")
                                         }
                                     )
                                 }"""
        
        new_content = content[:pos] + correct_block + content[replace_end:]
        with open(filepath, "w", encoding="utf-8") as f:
            f.write(new_content)
        print("REPAIR SUCCESS")
    else:
        print("ERROR: Leftover end pattern not found")
else:
    print("ERROR: Broken pattern not found")
