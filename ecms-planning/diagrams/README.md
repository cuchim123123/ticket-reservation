# Diagram source inventory

The numbered SSD, SD and AD files and `logical-erd.puml` include their reviewed sources from the [implementation catalogue](../../docs/06-implementation/models/README.md). Render them within the repository so PlantUML can resolve those relative paths. The catalogue links each figure to its standalone SVG.

The local [conceptual ERD](conceptual-erd.svg) matches the catalogue overview. Render its DOT source with `dot -Tsvg conceptual-erd.dot -o conceptual-erd.svg`. Other files in this directory are historical planning material.
