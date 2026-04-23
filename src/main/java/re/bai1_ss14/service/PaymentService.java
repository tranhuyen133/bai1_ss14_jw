package re.bai1_ss14.service;

import org.hibernate.Session;
import re.bai1_ss14.config.HibernateUtils;
import re.bai1_ss14.model.Order;
import re.bai1_ss14.model.Wallet;

public class PaymentService {
    public void processPayment(Long orderId, Long walletId, double totalAmount) {
        Session session = HibernateUtils.getSessionFactory().openSession();
        // Mở Session để làm việc với database.
        // Lỗi ở đây: mới chỉ có Session, chưa hề beginTransaction().
        // Nghĩa là 2 thao tác cập nhật Order và Wallet chưa được đặt trong 1 giao dịch thống nhất.

        try {
            // 1. Cập nhật trạng thái đơn hàng
            Order order = session.get(Order.class, orderId);
            // Lấy đơn hàng từ database theo id.

            order.setStatus("PAID");
            // Đổi trạng thái đơn hàng sang PAID.

            session.update(order);
            // Đẩy thay đổi của Order vào context thao tác với DB.
            // Về mặt nghiệp vụ, đây mới chỉ là bước 1 của thanh toán.
            // Nhưng do chưa có Transaction rõ ràng nên không có cơ chế đảm bảo
            // "hoặc cả 2 bước cùng thành công, hoặc cả 2 cùng thất bại".

            // Giả lập lỗi hệ thống bất ngờ (Ví dụ: Mất kết nối đến Service Ví)
            if (true) {
                throw new RuntimeException("Kết nối đến cổng thanh toán thất bại!");
            }
            // Chương trình bị lỗi NGAY SAU khi đã cập nhật trạng thái Order,
            // nhưng CHƯA chạy đến bước trừ tiền ví.
            // Đây chính là nguyên nhân sinh ra dữ liệu sai lệch:
            // - Order có thể đã chuyển sang PAID
            // - Wallet vẫn chưa bị trừ tiền

            // 2. Trừ tiền trong ví khách hàng
            Wallet wallet = session.get(Wallet.class, walletId);
            // Đáng lẽ sẽ lấy ví khách hàng ở đây, nhưng thực tế không chạy tới vì đã bị throw lỗi phía trên.

            wallet.setBalance(wallet.getBalance() - totalAmount);
            // Đáng lẽ sẽ trừ số dư ví ở đây.

            session.update(wallet);
            // Đáng lẽ sẽ cập nhật ví xuống DB ở đây.
            // Nhưng toàn bộ đoạn này không được thực thi vì exception đã xảy ra trước đó.

        } catch (Exception e) {
            System.out.println("Lỗi hệ thống: " + e.getMessage());
            // Code hiện tại chỉ bắt lỗi và in ra màn hình.
            // Sai ở chỗ: không có rollback() để hủy những thay đổi đã thực hiện trước đó.
            // Vì vậy nếu Order đã bị đổi trạng thái trước khi lỗi xảy ra,
            // hệ thống không có cơ chế quay lui để trả dữ liệu về trạng thái ban đầu.

        } finally {
            session.close();
            // Đóng Session.
            // Nhưng đóng Session không đồng nghĩa với rollback transaction.
            // Vì code không hề có beginTransaction(), commit(), rollback()
            // nên vòng đời giao dịch đang bị thiếu nghiêm trọng.
        }
    }
}