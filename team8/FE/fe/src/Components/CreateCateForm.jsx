import React, { useState, useEffect } from "react";
import "./CreateCateForm.css";
import { useNavigate } from "react-router-dom";

const CreateCateForm = ({ onClose }) => {
    const [formData, setFormData] = useState({
        name: "",
        description: ""

    });
    const navigate = useNavigate();





    const handleChange = (e) => {
        const { name, value } = e.target;
        setFormData((prev) => ({ ...prev, [name]: value }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        try {
            const response = await fetch("http://localhost:8080/api/categories", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                },
                credentials: "include",
                body: JSON.stringify(formData),
            });

            if (!response.ok) throw new Error("Tạo sản phẩm thất bại");

            const result = await response.json();
            console.log("Tạo thành công:", result);
            alert("✅ Tạo sản phẩm thành công!");
            navigate("/admin");
            setTimeout(() => {
                onClose();
            }, 100);
        } catch (error) {
            console.error("Lỗi khi tạo sản phẩm:", error);
            alert("🚫 Không thể tạo sản phẩm. Vui lòng thử lại.");
        }
    };

    return (
        <div className="popup-overlay">
            <div className="popup-form">
                <h2 className="mb-4 text-xl font-bold">Tạo category mới</h2>
                <form onSubmit={handleSubmit} className="form-fields">
                    <input
                        name="name"
                        placeholder="Tên loại sản phẩm"
                        value={formData.name}
                        onChange={handleChange}
                        required
                    />
                    <input
                        name="description"
                        placeholder="Mô tả"
                        value={formData.description}
                        onChange={handleChange}
                        required
                    />

                    <div className="form-actions">
                        <button type="submit">Tạo</button>
                        <button type="button" onClick={onClose}>Hủy</button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default CreateCateForm;
