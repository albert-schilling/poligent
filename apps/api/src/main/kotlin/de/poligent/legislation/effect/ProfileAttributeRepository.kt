package de.poligent.legislation.effect

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

/** Reads the `profile_attributes` table, which a migration fills. */
@Repository
class ProfileAttributeRepository(private val jdbc: JdbcClient) {
    /** The stored attributes, without their allowed values: only the code knows those. */
    fun attributes(): List<ProfileAttribute> = jdbc
        .sql(
            """
            select a.name, a.category, a.type, d.name as depends_on
            from profile_attributes a
            left join profile_attributes d on d.id = a.depends_on_id
            """,
        ).query { rs, _ ->
            ProfileAttribute(
                name = rs.getString("name"),
                category = AttributeCategory.valueOf(rs.getString("category")),
                type = AttributeType.valueOf(rs.getString("type")),
                dependsOn = rs.getString("depends_on"),
            )
        }.list()
}
