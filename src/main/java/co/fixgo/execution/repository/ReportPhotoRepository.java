package co.fixgo.execution.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.fixgo.execution.model.ReportPhoto;

public interface ReportPhotoRepository extends JpaRepository<ReportPhoto, Long> {

    List<ReportPhoto> findByReportIdOrderByIdAsc(Long reportId);

    List<ReportPhoto> findByReportIdInOrderByIdAsc(List<Long> reportIds);
}
