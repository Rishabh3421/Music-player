import sys

def main():
    with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
        content = f.read()
    
    # 1. extract all imports and move them to the top
    lines = content.split('\n')
    imports = []
    other_lines = []
    
    for line in lines:
        if line.strip().startswith('import '):
            imports.append(line.strip())
        else:
            other_lines.append(line)
            
    # deduplicate imports
    imports = sorted(list(set(imports)))
    
    # ensure these are there
    imports.append("import androidx.compose.ui.window.Dialog")
    imports.append("import androidx.compose.ui.window.DialogProperties")
    imports.append("import androidx.compose.foundation.rememberScrollState")
    imports.append("import androidx.compose.foundation.verticalScroll")
    imports.append("import androidx.compose.foundation.border")
    
    imports = sorted(list(set(imports)))
    
    # Add FrostedBackground back
    frosted_bg = """
@Composable
fun FrostedBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(Color(0xFF0B0A11))
                val gridColor = Color.White.copy(alpha = 0.05f)
                val cellSize = 100f
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                    x += cellSize
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                    y += cellSize
                }
            }
    ) {
        content()
    }
}
"""
    
    final_content = "package com.example\n\n" + "\n".join(imports) + "\n\n" + "\n".join([l for l in other_lines if not l.startswith("package ")]) + "\n" + frosted_bg
    
    with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
        f.write(final_content)
        
main()
