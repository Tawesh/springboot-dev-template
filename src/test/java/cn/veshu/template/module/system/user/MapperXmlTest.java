package cn.veshu.template.module.system.user;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验 mapper XML 能被 MyBatis 正常解析并注册语句。
 */
class MapperXmlTest {

    @Test
    void shouldParseRoleMapperXml() throws Exception {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        String resource = "mapper/system/RoleMapper.xml";
        try (InputStream in = Resources.getResourceAsStream(resource)) {
            XMLMapperBuilder builder = new XMLMapperBuilder(
                    in, configuration, resource, configuration.getSqlFragments());
            builder.parse();
        }
        assertTrue(configuration.hasStatement(
                "cn.veshu.template.module.system.role.mapper.RoleMapper.selectRoleCodesByUserId"));
    }
}
