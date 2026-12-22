package org.glygen.tablemaker.persistence.dao;

import java.util.List;
import java.util.Optional;

import org.glygen.tablemaker.persistence.UserEntity;
import org.glygen.tablemaker.persistence.glycan.GlycanCodeFormatDescriptor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GlycancodeFormatRepository extends JpaRepository<GlycanCodeFormatDescriptor, Long> {
	List<GlycanCodeFormatDescriptor> findByNameEqualsIgnoreCaseAndSystem (String name, Boolean system);  // return system defined composition formats

	List<GlycanCodeFormatDescriptor> findBySystem(boolean system);
	List<GlycanCodeFormatDescriptor> findByUser(UserEntity user);

	Optional<GlycanCodeFormatDescriptor> findByIdAndUser(Long id, UserEntity user);

	List<GlycanCodeFormatDescriptor> findByNameEqualsIgnoreCaseAndUser(String name, UserEntity user);
}
